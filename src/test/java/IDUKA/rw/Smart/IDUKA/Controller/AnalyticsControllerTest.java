package IDUKA.rw.Smart.IDUKA.Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.Service.AiForecastService;
import IDUKA.rw.Smart.IDUKA.Service.FinancialTrendsService;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.dto.PeriodSummary;
import IDUKA.rw.Smart.IDUKA.dto.SummaryPeriod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AnalyticsControllerTest {

    private final ProductRepository productRepository = mock(ProductRepository.class);
    private final CustomerLoanRepository loanRepository = mock(CustomerLoanRepository.class);
    private final ExpenseRepository expenseRepository = mock(ExpenseRepository.class);
    private final PaymentRepository paymentRepository = mock(PaymentRepository.class);
    private final SaleRepository saleRepository = mock(SaleRepository.class);
    private final CustomerRepository customerRepository = mock(CustomerRepository.class);
    private final OwnerContext ownerContext = mock(OwnerContext.class);
    private final AnalyticsController controller = new AnalyticsController(
            productRepository,
            loanRepository,
            paymentRepository,
            expenseRepository,
            saleRepository,
            customerRepository,
            ownerContext,
            mock(FinancialTrendsService.class),
            mock(AiForecastService.class));

    @BeforeEach
    void setUp() {
        when(ownerContext.currentShopId()).thenReturn(7L);
        when(saleRepository.sumSalesRevenueByShopIdAndCreatedAtRange(
                org.mockito.ArgumentMatchers.eq(7L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("100.00"));
        when(saleRepository.sumOutstandingBalanceByShopIdAndCreatedAtRange(
                org.mockito.ArgumentMatchers.eq(7L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("8.00"));
        when(saleRepository.sumOutstandingBalance(7L)).thenReturn(new BigDecimal("12.00"));
        when(saleRepository.sumCostOfGoodsSoldByShopIdAndCreatedAtRange(
                org.mockito.ArgumentMatchers.eq(7L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("40.00"));
        when(loanRepository.sumOutstandingBalanceByShopIdAndCreatedAtRange(
                org.mockito.ArgumentMatchers.eq(7L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("2.00"));
        when(loanRepository.sumOutstandingBalance(7L)).thenReturn(new BigDecimal("4.00"));
        when(expenseRepository.sumByShopIdAndIncurredOnRange(
                org.mockito.ArgumentMatchers.eq(7L), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new BigDecimal("10.00"));
        when(paymentRepository.sumInterestRevenueByShopIdAndPaidAtRange(
                org.mockito.ArgumentMatchers.eq(7L), any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(new BigDecimal("5.00"));
        when(productRepository.countByShopId(7L)).thenReturn(6L);
        when(productRepository.countLowStockProducts(7L)).thenReturn(2L);
        when(productRepository.sumInventoryRetailValue(7L)).thenReturn(new BigDecimal("400.00"));
        when(productRepository.sumQuantityByShopIdAndUnit(7L, ProductUnit.PIECE))
                .thenReturn(BigDecimal.TEN);
        when(productRepository.sumQuantityByShopIdAndUnit(7L, ProductUnit.KG))
                .thenReturn(new BigDecimal("2.500"));
        when(productRepository.sumQuantityByShopIdAndUnit(7L, ProductUnit.LTR))
                .thenReturn(new BigDecimal("3.250"));
    }

    @Test
    void summarizesCalendarDayMonthAndYearWithPeriodAndCurrentOutstanding() {
        LocalDate today = LocalDate.now();

        for (SummaryPeriod period : SummaryPeriod.values()) {
            PeriodSummary summary = controller.getPeriodSummary(period);
            LocalDate expectedStart = switch (period) {
                case DAILY -> today;
                case MONTHLY -> today.withDayOfMonth(1);
                case YEARLY -> today.withDayOfYear(1);
            };

            assertEquals(period, summary.period());
            assertEquals(expectedStart, summary.startDate());
            assertEquals(today, summary.endDate());
            assertEquals(new BigDecimal("100.00"), summary.salesRevenue());
            assertEquals(new BigDecimal("10.00"), summary.outstandingFromPeriod());
            assertEquals(new BigDecimal("16.00"), summary.currentOutstandingBalance());
            assertEquals(new BigDecimal("40.00"), summary.costOfGoodsSold());
            assertEquals(new BigDecimal("60.00"), summary.grossProfit());
            assertEquals(new BigDecimal("55.00"), summary.netProfit());
            assertEquals(6, summary.productCount());
            assertEquals(2, summary.lowStockProductCount());
            assertEquals(new BigDecimal("2.500"), summary.kilogramsInStock());
        }

        ArgumentCaptor<LocalDateTime> starts = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> ends = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(saleRepository, times(3)).sumSalesRevenueByShopIdAndCreatedAtRange(
                org.mockito.ArgumentMatchers.eq(7L), starts.capture(), ends.capture());
        List<LocalDateTime> expectedStarts = List.of(
                today.atStartOfDay(),
                today.withDayOfMonth(1).atStartOfDay(),
                today.withDayOfYear(1).atStartOfDay());
        assertEquals(expectedStarts, starts.getAllValues());
        assertEquals(List.of(
                today.plusDays(1).atStartOfDay(),
                today.plusDays(1).atStartOfDay(),
                today.plusDays(1).atStartOfDay()), ends.getAllValues());
    }
}
