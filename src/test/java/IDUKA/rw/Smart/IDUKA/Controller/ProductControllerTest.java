package IDUKA.rw.Smart.IDUKA.Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Model.Shop;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.Repository.StockMovementRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.dto.ProductRequest;
import IDUKA.rw.Smart.IDUKA.dto.StockAdjustmentRequest;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class ProductControllerTest {

    private final ProductRepository productRepository = org.mockito.Mockito.mock(ProductRepository.class);
    private final StockMovementRepository stockMovementRepository =
            org.mockito.Mockito.mock(StockMovementRepository.class);
    private final SaleRepository saleRepository = org.mockito.Mockito.mock(SaleRepository.class);
    private final OwnerContext ownerContext = org.mockito.Mockito.mock(OwnerContext.class);
    private final Shop shop = org.mockito.Mockito.mock(Shop.class);
    private final ProductController controller =
            new ProductController(productRepository, stockMovementRepository, saleRepository, ownerContext);

    ProductControllerTest() {
        when(ownerContext.currentShopId()).thenReturn(1L);
        when(ownerContext.currentShop()).thenReturn(shop);
    }

    @Test
    void stockAdjustmentCanRemoveUnitsWithoutGoingBelowZero() {
        Product product = new Product();
        product.setQuantity(BigDecimal.valueOf(5));
        when(productRepository.findByIdForUpdateAndShopId(1L, 1L)).thenReturn(Optional.of(product));
        when(productRepository.save(product)).thenReturn(product);

        Product updated = controller.adjustStock(1L, new StockAdjustmentRequest(-3));

        assertEquals(BigDecimal.valueOf(2), updated.getQuantity());
        verify(productRepository).save(product);
        verify(stockMovementRepository).save(org.mockito.ArgumentMatchers.argThat(
                movement -> movement.getProduct() == product
                        && movement.getQuantityChange().compareTo(BigDecimal.valueOf(-3)) == 0
                        && movement.getQuantityAfter().compareTo(BigDecimal.valueOf(2)) == 0
                        && movement.getReason().equals("Manual stock adjustment")));
    }

    @Test
    void stockAdjustmentRejectsRemovingMoreThanAvailable() {
        Product product = new Product();
        product.setQuantity(BigDecimal.valueOf(2));
        when(productRepository.findByIdForUpdateAndShopId(1L, 1L)).thenReturn(Optional.of(product));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> controller.adjustStock(1L, new StockAdjustmentRequest(-3)));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(BigDecimal.valueOf(2), product.getQuantity());
        verify(productRepository, never()).save(product);
    }

    @Test
    void createProductRejectsDuplicateSku() {
        when(productRepository.existsBySkuAndShopId("SKU-1", 1L)).thenReturn(true);
        ProductRequest request = new ProductRequest(
                "Tea", "SKU-1", null, 10, BigDecimal.ONE, BigDecimal.TEN, 2);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.createProduct(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(productRepository, never()).save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void createProductStoresImageUrlAndOpeningStockMovement() {
        ProductRequest request = new ProductRequest(
                "Tea", null, "Drinks", 4, BigDecimal.ONE, BigDecimal.TEN, 1, "https://shop.example/tea.jpg");
        when(productRepository.save(org.mockito.ArgumentMatchers.any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Product created = controller.createProduct(request);

        assertEquals("https://shop.example/tea.jpg", created.getImageUrl());
        verify(stockMovementRepository).save(org.mockito.ArgumentMatchers.argThat(
                movement -> movement.getProduct() == created
                        && movement.getQuantityChange().compareTo(BigDecimal.valueOf(4)) == 0
                        && movement.getMovementType().equals("OPENING")));
    }

    @Test
    void createsKilogramProductWithFractionalOpeningStock() {
        ProductRequest request = new ProductRequest(
                "Rice", null, "Food", new BigDecimal("2.375"), BigDecimal.ONE, BigDecimal.TEN,
                new BigDecimal("0.500"), null, ProductUnit.KG);
        when(productRepository.save(org.mockito.ArgumentMatchers.any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Product created = controller.createProduct(request);

        assertEquals(ProductUnit.KG, created.getUnit());
        assertEquals(new BigDecimal("2.375"), created.getQuantity());
        verify(stockMovementRepository).save(org.mockito.ArgumentMatchers.argThat(
                movement -> movement.getQuantityChange().compareTo(new BigDecimal("2.375")) == 0));
    }

    @Test
    void rejectsFractionalPieceStock() {
        ProductRequest request = new ProductRequest(
                "Tea", null, "Drinks", new BigDecimal("1.5"), BigDecimal.ONE, BigDecimal.TEN,
                BigDecimal.ONE, null, ProductUnit.PIECE);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.createProduct(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(productRepository, never()).save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void createProductRejectsNonHttpImageUrl() {
        ProductRequest request = new ProductRequest(
                "Tea", null, "Drinks", 4, BigDecimal.ONE, BigDecimal.TEN, 1, "file:///tea.jpg");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.createProduct(request));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(productRepository, never()).save(org.mockito.ArgumentMatchers.any(Product.class));
    }

    @Test
    void productLookupIsScopedToTheAuthenticatedOwnersShop() {
        Product product = new Product();
        when(productRepository.findByIdAndShopId(9L, 1L)).thenReturn(Optional.of(product));

        assertEquals(product, controller.getProduct(9L));

        verify(productRepository).findByIdAndShopId(9L, 1L);
    }

    @Test
    void productFromAnotherShopIsNotFound() {
        when(productRepository.findByIdAndShopId(9L, 1L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> controller.getProduct(9L));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
