package IDUKA.rw.Smart.IDUKA.Service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.Expense;
import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.SaleItem;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.dto.AiForecast;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AiForecastServiceTest {

    private final SaleRepository saleRepository = org.mockito.Mockito.mock(SaleRepository.class);
    private final ProductRepository productRepository = org.mockito.Mockito.mock(ProductRepository.class);
    private final ExpenseRepository expenseRepository = org.mockito.Mockito.mock(ExpenseRepository.class);
    private final PaymentRepository paymentRepository = org.mockito.Mockito.mock(PaymentRepository.class);
    private final OwnerContext ownerContext = org.mockito.Mockito.mock(OwnerContext.class);
    private final AiForecastService service = new AiForecastService(
            saleRepository, productRepository, expenseRepository, paymentRepository, ownerContext);

    @Test
    void reportsInsufficientSalesHistoryWithoutInventingPredictions() {
        Long shopId = 12L;
        Product product = product(45L);
        when(ownerContext.currentShopId()).thenReturn(shopId);
        when(productRepository.findAllByShopIdOrderByNameAsc(shopId)).thenReturn(List.of(product));
        when(saleRepository.findAllForAiForecastByShopIdSince(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class))).thenReturn(List.of());
        when(expenseRepository.findAllByShopIdAndIncurredOnBetweenOrderByIncurredOnAsc(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.any(LocalDate.class),
                org.mockito.ArgumentMatchers.any(LocalDate.class))).thenReturn(List.of());
        when(paymentRepository.findAllByShopIdAndRevenueTypeAndPaidAtGreaterThanEqualOrderByPaidAtAsc(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class))).thenReturn(List.of());

        AiForecast forecast = service.getForecast();

        assertFalse(forecast.demandAvailable());
        assertFalse(forecast.salesAvailable());
        assertFalse(forecast.profitAvailable());
        assertEquals("INSUFFICIENT_SALES_HISTORY", forecast.status());
        assertEquals(0, forecast.historyDays());
        assertEquals(BigDecimal.ZERO.setScale(3), forecast.productDemand().get(0).suggestedRestockQuantity());
        assertEquals(BigDecimal.ZERO.setScale(3), forecast.productDemand().get(0).predictedDemand());
    }

    @Test
    void trainsPerShopModelsAndReturnsDemandSalesAndProfitForecastsWithEnoughHistory() {
        Long shopId = 12L;
        LocalDate today = LocalDate.now();
        Product product = product(45L);
        List<Sale> sales = new ArrayList<>();
        List<Expense> expenses = new ArrayList<>();
        for (int day = 184; day >= 0; day--) {
            LocalDate saleDate = today.minusDays(day);
            Sale sale = new Sale();
            ReflectionTestUtils.setField(sale, "createdAt", saleDate.atTime(12, 0));
            sale.setTotalAmount(new BigDecimal("125.00"));
            SaleItem item = new SaleItem();
            item.setProduct(product);
            item.setQuantity(BigDecimal.valueOf(saleDate.getDayOfWeek().getValue() == 1 ? 3 : 1));
            item.setUnitPrice(new BigDecimal("125.00"));
            item.setUnitCost(new BigDecimal("75.00"));
            sale.addItem(item);
            sales.add(sale);

            Expense expense = new Expense();
            expense.setAmount(new BigDecimal("20.00"));
            expense.setIncurredOn(saleDate);
            expenses.add(expense);
        }
        when(ownerContext.currentShopId()).thenReturn(shopId);
        when(productRepository.findAllByShopIdOrderByNameAsc(shopId)).thenReturn(List.of(product));
        when(saleRepository.findAllForAiForecastByShopIdSince(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class))).thenReturn(sales);
        when(expenseRepository.findAllByShopIdAndIncurredOnBetweenOrderByIncurredOnAsc(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.any(LocalDate.class),
                org.mockito.ArgumentMatchers.any(LocalDate.class))).thenReturn(expenses);
        when(paymentRepository.findAllByShopIdAndRevenueTypeAndPaidAtGreaterThanEqualOrderByPaidAtAsc(
                org.mockito.ArgumentMatchers.eq(shopId),
                org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.any(LocalDateTime.class))).thenReturn(List.of());

        AiForecast forecast = service.getForecast();

        assertTrue(forecast.demandAvailable());
        assertTrue(forecast.salesAvailable());
        assertTrue(forecast.profitAvailable());
        assertEquals("READY", forecast.status());
        assertEquals("READY", forecast.profitStatus());
        assertEquals(185, forecast.historyDays());
        assertEquals(30, forecast.forecastDays());
        assertNotNull(forecast.predictedSalesRevenue());
        assertNotNull(forecast.predictedNetProfit());
        assertEquals(1, forecast.productDemand().size());
        assertEquals(product.getId(), forecast.productDemand().get(0).productId());
    }

    private Product product(Long id) {
        Product product = new Product();
        ReflectionTestUtils.setField(product, "id", id);
        product.setName("Rice");
        product.setQuantity(BigDecimal.valueOf(5));
        product.setUnitCost(new BigDecimal("75.00"));
        product.setUnitPrice(new BigDecimal("125.00"));
        return product;
    }
}
