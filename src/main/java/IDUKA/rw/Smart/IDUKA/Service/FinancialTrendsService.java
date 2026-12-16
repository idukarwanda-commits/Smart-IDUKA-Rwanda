package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.CustomerLoan;
import IDUKA.rw.Smart.IDUKA.Model.Expense;
import IDUKA.rw.Smart.IDUKA.Model.Payment;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.SaleItem;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.dto.CreditWarning;
import IDUKA.rw.Smart.IDUKA.dto.CustomerCreditPoint;
import IDUKA.rw.Smart.IDUKA.dto.CustomerSummary;
import IDUKA.rw.Smart.IDUKA.dto.FinancialTrends;
import IDUKA.rw.Smart.IDUKA.dto.MonthlyFinancePoint;
import IDUKA.rw.Smart.IDUKA.dto.ProfitForecast;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FinancialTrendsService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final BigDecimal HISTORY_TOLERANCE = new BigDecimal("0.01");
    private static final int HISTORY_MONTHS = 12;
    private static final int FORECAST_DAYS = 90;

    private final SaleRepository saleRepository;
    private final CustomerLoanRepository loanRepository;
    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;
    private final CustomerRepository customerRepository;
    private final OwnerContext ownerContext;

    public FinancialTrendsService(
            SaleRepository saleRepository,
            CustomerLoanRepository loanRepository,
            PaymentRepository paymentRepository,
            ExpenseRepository expenseRepository,
            CustomerRepository customerRepository,
            OwnerContext ownerContext) {
        this.saleRepository = saleRepository;
        this.loanRepository = loanRepository;
        this.paymentRepository = paymentRepository;
        this.expenseRepository = expenseRepository;
        this.customerRepository = customerRepository;
        this.ownerContext = ownerContext;
    }

    @Transactional(readOnly = true)
    public FinancialTrends getTrends() {
        Long shopId = ownerContext.currentShopId();
        YearMonth lastCompleteMonth = YearMonth.now().minusMonths(1);
        YearMonth firstMonth = lastCompleteMonth.minusMonths(HISTORY_MONTHS - 1);
        Map<YearMonth, MonthlyValues> monthlyValues = new LinkedHashMap<>();
        for (int monthIndex = 0; monthIndex < HISTORY_MONTHS; monthIndex++) {
            monthlyValues.put(firstMonth.plusMonths(monthIndex), new MonthlyValues());
        }

        BigDecimal openingCredit = ZERO;
        Map<Long, BigDecimal> openingCustomerCredit = new HashMap<>();
        Map<YearMonth, BigDecimal> monthlyCreditChanges = new HashMap<>();
        Map<YearMonth, Map<Long, BigDecimal>> monthlyCustomerCreditChanges = new HashMap<>();
        Map<Long, Long> saleCustomerIds = new HashMap<>();
        Map<Long, Long> loanCustomerIds = new HashMap<>();
        Map<Long, BigDecimal> eventCustomerBalances = new HashMap<>();
        BigDecimal eventOutstandingCredit = ZERO;
        boolean historicalCostsApproximate = false;

        List<Sale> sales = saleRepository.findAllForAnalyticsByShopId(shopId);
        for (Sale sale : sales) {
            Long customerId = sale.getCustomerId();
            saleCustomerIds.put(sale.getId(), customerId);
            eventOutstandingCredit = eventOutstandingCredit.add(sale.getTotalAmount());
            addBalance(eventCustomerBalances, customerId, sale.getTotalAmount());
            openingCredit = addCreditChange(
                    YearMonth.from(sale.getCreatedAt()),
                    customerId,
                    sale.getTotalAmount(),
                    firstMonth,
                    lastCompleteMonth,
                    openingCredit,
                    openingCustomerCredit,
                    monthlyCreditChanges,
                    monthlyCustomerCreditChanges);

            YearMonth month = YearMonth.from(sale.getCreatedAt());
            MonthlyValues values = monthlyValues.get(month);
            if (values != null) {
                values.salesRevenue = values.salesRevenue.add(sale.getTotalAmount());
                for (SaleItem item : sale.getItems()) {
                    BigDecimal unitCost = item.getUnitCost();
                    if (unitCost == null) {
                        unitCost = item.getProduct().getUnitCost();
                        historicalCostsApproximate = true;
                    }
                    values.costOfGoodsSold = values.costOfGoodsSold.add(
                            unitCost.multiply(item.getQuantity()).setScale(2, RoundingMode.HALF_UP));
                }
            }
        }

        List<CustomerLoan> loans = loanRepository.findAllByShopIdOrderByCreatedAtAsc(shopId);
        for (CustomerLoan loan : loans) {
            Long customerId = loan.getCustomerId();
            loanCustomerIds.put(loan.getId(), customerId);
            eventOutstandingCredit = eventOutstandingCredit.add(loan.getAmount());
            addBalance(eventCustomerBalances, customerId, loan.getAmount());
            openingCredit = addCreditChange(
                    YearMonth.from(loan.getCreatedAt()),
                    customerId,
                    loan.getAmount(),
                    firstMonth,
                    lastCompleteMonth,
                    openingCredit,
                    openingCustomerCredit,
                    monthlyCreditChanges,
                    monthlyCustomerCreditChanges);
        }

        List<Payment> payments = paymentRepository.findAllByShopIdOrderByPaidAtAsc(shopId);
        for (Payment payment : payments) {
            YearMonth month = YearMonth.from(payment.getPaidAt());
            if (Payment.INTEREST_REVENUE.equals(payment.getRevenueType())) {
                MonthlyValues values = monthlyValues.get(month);
                if (values != null) {
                    values.interestRevenue = values.interestRevenue.add(payment.getAmount());
                }
                continue;
            }

            Long customerId = null;
            if (payment.getSaleId() != null) {
                customerId = saleCustomerIds.get(payment.getSaleId());
            } else if (payment.getLoanId() != null) {
                customerId = loanCustomerIds.get(payment.getLoanId());
            } else {
                continue;
            }
            eventOutstandingCredit = eventOutstandingCredit.subtract(payment.getAmount());
            addBalance(eventCustomerBalances, customerId, payment.getAmount().negate());
            openingCredit = addCreditChange(
                    month,
                    customerId,
                    payment.getAmount().negate(),
                    firstMonth,
                    lastCompleteMonth,
                    openingCredit,
                    openingCustomerCredit,
                    monthlyCreditChanges,
                    monthlyCustomerCreditChanges);
        }

        List<Expense> expenses = expenseRepository.findAllByShopIdAndIncurredOnBetweenOrderByIncurredOnAsc(
                shopId, firstMonth.atDay(1), lastCompleteMonth.atEndOfMonth());
        Set<YearMonth> monthsWithExpenses = new HashSet<>();
        for (Expense expense : expenses) {
            YearMonth month = YearMonth.from(expense.getIncurredOn());
            MonthlyValues values = monthlyValues.get(month);
            if (values != null) {
                values.operatingExpenses = values.operatingExpenses.add(expense.getAmount());
                monthsWithExpenses.add(month);
            }
        }
        YearMonth firstTrackedMonth = expenseRepository.findFirstByShopIdOrderByIncurredOnAsc(shopId)
                .map(expense -> YearMonth.from(expense.getIncurredOn()))
                .orElse(null);

        List<CustomerSummary> customers = customerRepository.findAllSummariesByShopId(shopId);
        Map<Long, List<BigDecimal>> customerCreditHistory = new HashMap<>();
        BigDecimal runningCredit = openingCredit;
        Map<Long, BigDecimal> runningCustomerCredit = new HashMap<>(openingCustomerCredit);
        List<MonthlyFinancePoint> history = new ArrayList<>();
        for (Map.Entry<YearMonth, MonthlyValues> entry : monthlyValues.entrySet()) {
            YearMonth month = entry.getKey();
            runningCredit = nonNegative(runningCredit.add(monthlyCreditChanges.getOrDefault(month, ZERO)));
            Map<Long, BigDecimal> customerChanges = monthlyCustomerCreditChanges.getOrDefault(month, Map.of());
            customerChanges.forEach((customerId, amount) ->
                    addBalance(runningCustomerCredit, customerId, amount));
            for (CustomerSummary customer : customers) {
                customerCreditHistory.computeIfAbsent(customer.customerId(), ignored -> new ArrayList<>())
                        .add(nonNegative(runningCustomerCredit.getOrDefault(customer.customerId(), ZERO)));
            }

            MonthlyValues values = entry.getValue();
            BigDecimal grossProfit = values.salesRevenue.subtract(values.costOfGoodsSold);
            BigDecimal netProfit = firstTrackedMonth != null
                    && !month.isBefore(firstTrackedMonth)
                    && monthsWithExpenses.contains(month)
                    ? grossProfit.add(values.interestRevenue).subtract(values.operatingExpenses)
                    : null;
            history.add(new MonthlyFinancePoint(
                    month.toString(),
                    values.salesRevenue,
                    values.costOfGoodsSold,
                    grossProfit,
                    values.interestRevenue,
                    netProfit == null ? null : values.operatingExpenses,
                    netProfit,
                    runningCredit));
        }

        BigDecimal currentOutstandingCredit = loanRepository.sumOutstandingBalance(shopId)
                .add(saleRepository.sumOutstandingBalance(shopId));
        boolean creditHistoryApproximate = eventOutstandingCredit.subtract(currentOutstandingCredit).abs()
                .compareTo(HISTORY_TOLERANCE) > 0;
        for (CustomerSummary customer : customers) {
            BigDecimal eventBalance = nonNegative(eventCustomerBalances.getOrDefault(customer.customerId(), ZERO));
            if (eventBalance.subtract(customer.outstandingCredit()).abs().compareTo(HISTORY_TOLERANCE) > 0) {
                creditHistoryApproximate = true;
                break;
            }
        }

        List<CustomerCreditPoint> creditPoints = customers.stream()
                .map(customer -> new CustomerCreditPoint(
                        customer.customerId(),
                        customer.name(),
                        customer.totalPurchases(),
                        customer.outstandingCredit(),
                        customer.creditLimit()))
                .toList();
        List<CreditWarning> creditWarnings = buildCreditWarnings(
                customers, loans, customerCreditHistory, creditHistoryApproximate);
        ProfitForecast profitForecast = createForecast(
                history, firstTrackedMonth, monthsWithExpenses.size(), monthsWithExpenses.contains(lastCompleteMonth));

        return new FinancialTrends(
                history,
                currentOutstandingCredit,
                creditPoints,
                creditWarnings,
                profitForecast,
                historicalCostsApproximate,
                creditHistoryApproximate);
    }

    private List<CreditWarning> buildCreditWarnings(
            List<CustomerSummary> customers,
            List<CustomerLoan> loans,
            Map<Long, List<BigDecimal>> customerCreditHistory,
            boolean creditHistoryApproximate) {
        Map<Long, Boolean> overdueCustomers = new HashMap<>();
        for (CustomerLoan loan : loans) {
            if (loan.getDueDate() != null
                    && loan.getDueDate().isBefore(LocalDate.now())
                    && loan.getOutstandingBalance().signum() > 0) {
                overdueCustomers.put(loan.getCustomerId(), true);
            }
        }

        List<CreditWarning> warnings = new ArrayList<>();
        for (CustomerSummary customer : customers) {
            List<String> reasons = new ArrayList<>();
            if (overdueCustomers.containsKey(customer.customerId())) {
                reasons.add("OVERDUE");
            }
            if (!creditHistoryApproximate
                    && hasThreeConsecutiveMonthlyIncreases(customerCreditHistory.get(customer.customerId()))) {
                reasons.add("RISING_THREE_MONTHS");
            }
            if (customer.creditLimit() != null
                    && customer.outstandingCredit().compareTo(customer.creditLimit()) > 0) {
                reasons.add("OVER_LIMIT");
            }
            if (!reasons.isEmpty()) {
                warnings.add(new CreditWarning(
                        customer.customerId(),
                        customer.name(),
                        customer.outstandingCredit(),
                        customer.creditLimit(),
                        reasons));
            }
        }
        return warnings;
    }

    private boolean hasThreeConsecutiveMonthlyIncreases(List<BigDecimal> balances) {
        if (balances == null || balances.size() < 4) {
            return false;
        }
        int firstIndex = balances.size() - 4;
        for (int index = firstIndex + 1; index < balances.size(); index++) {
            if (balances.get(index).compareTo(balances.get(index - 1)) <= 0) {
                return false;
            }
        }
        return true;
    }

    private ProfitForecast createForecast(
            List<MonthlyFinancePoint> history,
            YearMonth firstTrackedMonth,
            int expenseMonthsRecorded,
            boolean recentExpenseRecorded) {
        List<IndexedProfit> data = new ArrayList<>();
        for (int index = 0; index < history.size(); index++) {
            BigDecimal netProfit = history.get(index).netProfit();
            if (netProfit != null) {
                data.add(new IndexedProfit(index, netProfit));
            }
        }
        String firstMonth = firstTrackedMonth == null ? null : firstTrackedMonth.toString();
        String method = "LINEAR_TREND";
        String explanation = data.size() < 3 || expenseMonthsRecorded < 3 || !recentExpenseRecorded
                ? "RECORD_EXPENSES_FOR_THREE_COMPLETE_MONTHS"
                : "LEAST_SQUARES_TREND_OF_MONTHLY_NET_PROFIT";
        if (data.size() < 3 || expenseMonthsRecorded < 3 || !recentExpenseRecorded) {
            return new ProfitForecast(
                    false, FORECAST_DAYS, null, expenseMonthsRecorded, firstMonth, method, explanation);
        }

        double meanX = data.stream().mapToInt(IndexedProfit::index).average().orElse(0);
        double meanY = data.stream().mapToDouble(point -> point.value().doubleValue()).average().orElse(0);
        double numerator = 0;
        double denominator = 0;
        for (IndexedProfit point : data) {
            double xDifference = point.index() - meanX;
            numerator += xDifference * (point.value().doubleValue() - meanY);
            denominator += xDifference * xDifference;
        }
        double slope = denominator == 0 ? 0 : numerator / denominator;
        double projectedTotal = 0;
        for (int monthIndex = 1; monthIndex <= 3; monthIndex++) {
            double projectedX = history.size() - 1 + monthIndex;
            projectedTotal += meanY + slope * (projectedX - meanX);
        }
        BigDecimal projectedProfit = BigDecimal.valueOf(projectedTotal).setScale(2, RoundingMode.HALF_UP);
        return new ProfitForecast(
                true,
                FORECAST_DAYS,
                projectedProfit,
                expenseMonthsRecorded,
                firstMonth,
                method,
                explanation);
    }

    private BigDecimal addCreditChange(
            YearMonth month,
            Long customerId,
            BigDecimal change,
            YearMonth firstMonth,
            YearMonth lastCompleteMonth,
            BigDecimal openingCredit,
            Map<Long, BigDecimal> openingCustomerCredit,
            Map<YearMonth, BigDecimal> monthlyCreditChanges,
            Map<YearMonth, Map<Long, BigDecimal>> monthlyCustomerCreditChanges) {
        if (month.isBefore(firstMonth)) {
            if (customerId != null) {
                addBalance(openingCustomerCredit, customerId, change);
            }
            return openingCredit.add(change);
        }
        if (!month.isAfter(lastCompleteMonth)) {
            monthlyCreditChanges.merge(month, change, BigDecimal::add);
            if (customerId != null) {
                monthlyCustomerCreditChanges.computeIfAbsent(month, ignored -> new HashMap<>())
                        .merge(customerId, change, BigDecimal::add);
            }
        }
        return openingCredit;
    }

    private void addBalance(Map<Long, BigDecimal> balances, Long customerId, BigDecimal change) {
        if (customerId != null) {
            balances.merge(customerId, change, BigDecimal::add);
        }
    }

    private BigDecimal nonNegative(BigDecimal amount) {
        return amount.signum() < 0 ? ZERO : amount;
    }

    private static class MonthlyValues {
        private BigDecimal salesRevenue = ZERO;
        private BigDecimal costOfGoodsSold = ZERO;
        private BigDecimal interestRevenue = ZERO;
        private BigDecimal operatingExpenses = ZERO;
    }

    private record IndexedProfit(int index, BigDecimal value) {
    }
}
