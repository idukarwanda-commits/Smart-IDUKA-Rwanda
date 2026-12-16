package IDUKA.rw.Smart.IDUKA.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.Customer;
import IDUKA.rw.Smart.IDUKA.Model.Expense;
import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.SaleItem;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.dto.CustomerSummary;
import IDUKA.rw.Smart.IDUKA.dto.FinancialTrends;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FinancialTrendsServiceTest {

    private final SaleRepository saleRepository = org.mockito.Mockito.mock(SaleRepository.class);
    private final CustomerLoanRepository loanRepository = org.mockito.Mockito.mock(CustomerLoanRepository.class);
    private final PaymentRepository paymentRepository = org.mockito.Mockito.mock(PaymentRepository.class);
    private final ExpenseRepository expenseRepository = org.mockito.Mockito.mock(ExpenseRepository.class);
    private final CustomerRepository customerRepository = org.mockito.Mockito.mock(CustomerRepository.class);
    private final OwnerContext ownerContext = org.mockito.Mockito.mock(OwnerContext.class);
    private final FinancialTrendsService service = new FinancialTrendsService(
            saleRepository, loanRepository, paymentRepository, expenseRepository, customerRepository, ownerContext);

    @Test
    void showsTransparentNinetyDayForecastAndRisingOverLimitWarnings() {
        Long shopId = 12L;
        Long customerId = 45L;
        YearMonth lastCompleteMonth = YearMonth.now().minusMonths(1);
        Customer customer = new Customer();
        ReflectionTestUtils.setField(customer, "id", customerId);

        List<Sale> sales = new ArrayList<>();
        List<Expense> expenses = new ArrayList<>();
        BigDecimal totalCredit = BigDecimal.ZERO;
        for (int monthOffset = 3; monthOffset >= 0; monthOffset--) {
            YearMonth month = lastCompleteMonth.minusMonths(monthOffset);
            BigDecimal saleAmount = BigDecimal.valueOf(1000 + (3 - monthOffset) * 100L);
            Sale sale = new Sale();
            ReflectionTestUtils.setField(sale, "id", 100L + monthOffset);
            ReflectionTestUtils.setField(sale, "createdAt", month.atDay(10).atStartOfDay());
            sale.setCustomer(customer);
            sale.setTotalAmount(saleAmount);
            sale.setAmountPaid(BigDecimal.ZERO);

            Product product = new Product();
            product.setUnitCost(new BigDecimal("400"));
            SaleItem item = new SaleItem();
            item.setProduct(product);
            item.setQuantity(BigDecimal.ONE);
            item.setUnitPrice(saleAmount);
            item.setUnitCost(product.getUnitCost());
            sale.addItem(item);
            sales.add(sale);
            totalCredit = totalCredit.add(saleAmount);

            Expense expense = new Expense();
            expense.setAmount(new BigDecimal("100"));
            expense.setIncurredOn(month.atDay(12));
            expenses.add(expense);
        }

        when(ownerContext.currentShopId()).thenReturn(shopId);
        when(saleRepository.findAllForAnalyticsByShopId(shopId)).thenReturn(sales);
        when(saleRepository.sumOutstandingBalance(shopId)).thenReturn(totalCredit);
        when(loanRepository.findAllByShopIdOrderByCreatedAtAsc(shopId)).thenReturn(List.of());
        when(loanRepository.sumOutstandingBalance(shopId)).thenReturn(BigDecimal.ZERO);
        when(paymentRepository.findAllByShopIdOrderByPaidAtAsc(shopId)).thenReturn(List.of());
        when(expenseRepository.findAllByShopIdAndIncurredOnBetweenOrderByIncurredOnAsc(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.any(LocalDate.class),
                org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(expenses);
        when(expenseRepository.findFirstByShopIdOrderByIncurredOnAsc(shopId))
                .thenReturn(Optional.of(expenses.get(0)));
        when(customerRepository.findAllSummariesByShopId(shopId)).thenReturn(List.of(
                new CustomerSummary(
                        customerId,
                        "Aline",
                        null,
                        totalCredit,
                        totalCredit,
                        new BigDecimal("3500"),
                        4)));

        FinancialTrends trends = service.getTrends();

        assertEquals(12, trends.history().size());
        assertEquals(totalCredit, trends.currentOutstandingCredit());
        assertTrue(trends.profitForecast().available());
        assertEquals(4, trends.profitForecast().dataMonths());
        assertEquals(new BigDecimal("3000.00"), trends.profitForecast().projectedNetProfit());
        assertFalse(trends.historicalCostsApproximate());
        assertFalse(trends.creditHistoryApproximate());
        assertEquals(1, trends.creditWarnings().size());
        assertTrue(trends.creditWarnings().get(0).reasons().contains("RISING_THREE_MONTHS"));
        assertTrue(trends.creditWarnings().get(0).reasons().contains("OVER_LIMIT"));
    }

    @Test
    void doesNotForecastNetProfitBeforeThreeCompleteMonthsOfExpenseTracking() {
        Long shopId = 12L;
        YearMonth lastCompleteMonth = YearMonth.now().minusMonths(1);
        Expense earlierExpense = new Expense();
        earlierExpense.setAmount(new BigDecimal("100"));
        earlierExpense.setIncurredOn(lastCompleteMonth.minusMonths(1).atDay(4));
        Expense recentExpense = new Expense();
        recentExpense.setAmount(new BigDecimal("150"));
        recentExpense.setIncurredOn(lastCompleteMonth.atDay(4));
        List<Expense> expenses = List.of(earlierExpense, recentExpense);
        when(ownerContext.currentShopId()).thenReturn(shopId);
        when(saleRepository.findAllForAnalyticsByShopId(shopId)).thenReturn(List.of());
        when(saleRepository.sumOutstandingBalance(shopId)).thenReturn(BigDecimal.ZERO);
        when(loanRepository.findAllByShopIdOrderByCreatedAtAsc(shopId)).thenReturn(List.of());
        when(loanRepository.sumOutstandingBalance(shopId)).thenReturn(BigDecimal.ZERO);
        when(paymentRepository.findAllByShopIdOrderByPaidAtAsc(shopId)).thenReturn(List.of());
        when(expenseRepository.findAllByShopIdAndIncurredOnBetweenOrderByIncurredOnAsc(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.any(LocalDate.class),
                org.mockito.ArgumentMatchers.any(LocalDate.class)))
                .thenReturn(expenses);
        when(expenseRepository.findFirstByShopIdOrderByIncurredOnAsc(shopId)).thenReturn(Optional.of(earlierExpense));
        when(customerRepository.findAllSummariesByShopId(shopId)).thenReturn(List.of());

        FinancialTrends trends = service.getTrends();

        assertFalse(trends.profitForecast().available());
        assertEquals("RECORD_EXPENSES_FOR_THREE_COMPLETE_MONTHS", trends.profitForecast().explanation());
        assertEquals(2, trends.profitForecast().dataMonths());
    }
}
