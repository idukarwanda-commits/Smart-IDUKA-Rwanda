package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.Service.FinancialTrendsService;
import IDUKA.rw.Smart.IDUKA.Service.AiForecastService;
import IDUKA.rw.Smart.IDUKA.dto.AiForecast;
import IDUKA.rw.Smart.IDUKA.dto.DashboardAnalytics;
import IDUKA.rw.Smart.IDUKA.dto.FinancialTrends;
import IDUKA.rw.Smart.IDUKA.dto.TopCustomerSummary;
import IDUKA.rw.Smart.IDUKA.dto.PeriodSummary;
import IDUKA.rw.Smart.IDUKA.dto.SummaryPeriod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/analytics")
public class AnalyticsController {

    private final ProductRepository productRepository;
    private final CustomerLoanRepository loanRepository;
    private final PaymentRepository paymentRepository;
    private final ExpenseRepository expenseRepository;
    private final SaleRepository saleRepository;
    private final CustomerRepository customerRepository;
    private final OwnerContext ownerContext;
    private final FinancialTrendsService financialTrendsService;
    private final AiForecastService aiForecastService;

    public AnalyticsController(
            ProductRepository productRepository,
            CustomerLoanRepository loanRepository,
            PaymentRepository paymentRepository,
            ExpenseRepository expenseRepository,
            SaleRepository saleRepository,
            CustomerRepository customerRepository,
            OwnerContext ownerContext,
            FinancialTrendsService financialTrendsService,
            AiForecastService aiForecastService) {
        this.productRepository = productRepository;
        this.loanRepository = loanRepository;
        this.paymentRepository = paymentRepository;
        this.expenseRepository = expenseRepository;
        this.saleRepository = saleRepository;
        this.customerRepository = customerRepository;
        this.ownerContext = ownerContext;
        this.financialTrendsService = financialTrendsService;
        this.aiForecastService = aiForecastService;
    }

    @GetMapping("/dashboard")
    public DashboardAnalytics getDashboard() {
        Long shopId = ownerContext.currentShopId();
        var inventoryCostValue = productRepository.sumInventoryCostValue(shopId);
        var inventoryRetailValue = productRepository.sumInventoryRetailValue(shopId);
        TopCustomerSummary topCustomer = customerRepository.findTopCustomersByShopId(shopId, PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElse(null);
        return new DashboardAnalytics(
                productRepository.countByShopId(shopId),
                productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.PIECE),
                productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.KG),
                productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.LTR),
                inventoryCostValue,
                inventoryRetailValue,
                inventoryRetailValue.subtract(inventoryCostValue),
                productRepository.countLowStockProducts(shopId),
                loanRepository.sumOutstandingBalance(shopId).add(saleRepository.sumOutstandingBalance(shopId)),
                loanRepository.sumPaymentsReceived(shopId),
                loanRepository.countOpenLoans(shopId),
                saleRepository.countOutstanding(shopId),
                paymentRepository.sumInterestRevenueByShopId(shopId),
                topCustomer == null ? null : topCustomer.name(),
                topCustomer == null ? BigDecimal.ZERO : topCustomer.totalPurchases());
    }

    @GetMapping("/period-summary")
    public PeriodSummary getPeriodSummary(
            @RequestParam(defaultValue = "MONTHLY") SummaryPeriod period) {
        Long shopId = ownerContext.currentShopId();
        LocalDate today = LocalDate.now();
        LocalDate startDate;
        LocalDate endDateExclusive;
        switch (period) {
            case DAILY -> {
                startDate = today;
                endDateExclusive = today.plusDays(1);
            }
            case MONTHLY -> {
                startDate = today.withDayOfMonth(1);
                endDateExclusive = today.plusDays(1);
            }
            case YEARLY -> {
                startDate = today.withDayOfYear(1);
                endDateExclusive = today.plusDays(1);
            }
            default -> throw new IllegalStateException("Unsupported summary period: " + period);
        }

        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDateExclusive.atStartOfDay();
        BigDecimal salesRevenue = saleRepository.sumSalesRevenueByShopIdAndCreatedAtRange(shopId, start, end);
        BigDecimal outstandingFromPeriod = saleRepository
                .sumOutstandingBalanceByShopIdAndCreatedAtRange(shopId, start, end)
                .add(loanRepository.sumOutstandingBalanceByShopIdAndCreatedAtRange(shopId, start, end));
        BigDecimal currentOutstandingBalance = saleRepository.sumOutstandingBalance(shopId)
                .add(loanRepository.sumOutstandingBalance(shopId));
        BigDecimal expenses = expenseRepository.sumByShopIdAndIncurredOnRange(
                shopId, startDate, endDateExclusive);
        BigDecimal costOfGoodsSold = saleRepository.sumCostOfGoodsSoldByShopIdAndCreatedAtRange(shopId, start, end);
        BigDecimal grossProfit = salesRevenue.subtract(costOfGoodsSold);
        BigDecimal interestRevenue = paymentRepository.sumInterestRevenueByShopIdAndPaidAtRange(shopId, start, end);

        return new PeriodSummary(
                period,
                startDate,
                endDateExclusive.minusDays(1),
                salesRevenue,
                outstandingFromPeriod,
                currentOutstandingBalance,
                money(costOfGoodsSold),
                money(grossProfit),
                money(expenses),
                money(interestRevenue),
                money(grossProfit.add(interestRevenue).subtract(expenses)),
                productRepository.countByShopId(shopId),
                productRepository.countLowStockProducts(shopId),
                money(productRepository.sumInventoryRetailValue(shopId)),
                productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.PIECE),
                productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.KG),
                productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.LTR));
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @GetMapping("/trends")
    public FinancialTrends getTrends() {
        return financialTrendsService.getTrends();
    }

    @GetMapping("/ai-forecast")
    public AiForecast getAiForecast() {
        return aiForecastService.getForecast();
    }
}
