package IDUKA.rw.Smart.IDUKA.Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.Repository.StockMovementRepository;
import IDUKA.rw.Smart.IDUKA.Service.PaymentService;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.Service.CustomerService;
import IDUKA.rw.Smart.IDUKA.dto.SaleItemRequest;
import IDUKA.rw.Smart.IDUKA.dto.SaleRequest;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class SaleControllerTest {

    private final SaleRepository saleRepository = org.mockito.Mockito.mock(SaleRepository.class);
    private final ProductRepository productRepository = org.mockito.Mockito.mock(ProductRepository.class);
    private final StockMovementRepository stockMovementRepository =
            org.mockito.Mockito.mock(StockMovementRepository.class);
    private final PaymentService paymentService = org.mockito.Mockito.mock(PaymentService.class);
    private final OwnerContext ownerContext = org.mockito.Mockito.mock(OwnerContext.class);
    private final CustomerService customerService = org.mockito.Mockito.mock(CustomerService.class);
    private final Shop shop = org.mockito.Mockito.mock(Shop.class);
    private final SaleController controller = new SaleController(
            saleRepository, productRepository, stockMovementRepository, paymentService, ownerContext, customerService);

    SaleControllerTest() {
        when(ownerContext.currentShopId()).thenReturn(1L);
        when(ownerContext.currentShop()).thenReturn(shop);
    }

    @Test
    void saleDeductsStockAndWritesSaleMovement() {
        Product product = new Product();
        product.setQuantity(BigDecimal.valueOf(5));
        product.setUnitPrice(new BigDecimal("12.50"));
        when(productRepository.findByIdForUpdateAndShopId(3L, 1L)).thenReturn(Optional.of(product));
        when(saleRepository.save(org.mockito.ArgumentMatchers.any(Sale.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        SaleRequest request = new SaleRequest(null, List.of(new SaleItemRequest(3L, 2)));

        Sale sale = controller.createSale(request);

        assertEquals(BigDecimal.valueOf(3), product.getQuantity());
        assertEquals(new BigDecimal("25.00"), sale.getTotalAmount());
        verify(productRepository).save(product);
        verify(stockMovementRepository).save(org.mockito.ArgumentMatchers.argThat(
                movement -> movement.getProduct() == product
                        && movement.getQuantityChange().compareTo(BigDecimal.valueOf(-2)) == 0
                        && movement.getQuantityAfter().compareTo(BigDecimal.valueOf(3)) == 0
                        && movement.getMovementType().equals("SALE")));
    }

    @Test
    void saleDoesNotSaveWhenThereIsNotEnoughStock() {
        Product product = new Product();
        product.setQuantity(BigDecimal.ONE);
        product.setUnitPrice(new BigDecimal("12.50"));
        when(productRepository.findByIdForUpdateAndShopId(3L, 1L)).thenReturn(Optional.of(product));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.createSale(
                        new SaleRequest(null, List.of(new SaleItemRequest(3L, 2)))));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(BigDecimal.ONE, product.getQuantity());
        verify(saleRepository, never()).save(org.mockito.ArgumentMatchers.any(Sale.class));
        verify(stockMovementRepository, never()).save(
                org.mockito.ArgumentMatchers.any(IDUKA.rw.Smart.IDUKA.Model.StockMovement.class));
    }

    @Test
    void kilogramSaleAcceptsFractionalQuantityAndDeductsMatchingStock() {
        Product product = new Product();
        product.setUnit(ProductUnit.KG);
        product.setQuantity(new BigDecimal("2.500"));
        product.setUnitPrice(new BigDecimal("12.50"));
        product.setUnitCost(new BigDecimal("8.00"));
        when(productRepository.findByIdForUpdateAndShopId(3L, 1L)).thenReturn(Optional.of(product));
        when(saleRepository.save(org.mockito.ArgumentMatchers.any(Sale.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Sale sale = controller.createSale(new SaleRequest(
                null, List.of(new SaleItemRequest(3L, new BigDecimal("0.750")))));

        assertEquals(new BigDecimal("1.750"), product.getQuantity());
        assertEquals(new BigDecimal("9.38"), sale.getTotalAmount());
        assertEquals(ProductUnit.KG.name(), sale.getItems().get(0).getProductUnit());
    }

    @Test
    void rejectsFractionalSaleOfPieceProduct() {
        Product product = new Product();
        product.setQuantity(BigDecimal.ONE);
        when(productRepository.findByIdForUpdateAndShopId(3L, 1L)).thenReturn(Optional.of(product));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.createSale(new SaleRequest(
                        null, List.of(new SaleItemRequest(3L, new BigDecimal("0.5"))))));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(saleRepository, never()).save(org.mockito.ArgumentMatchers.any(Sale.class));
    }
}
