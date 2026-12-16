package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Model.StockMovement;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.Repository.StockMovementRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.dto.ProductRequest;
import IDUKA.rw.Smart.IDUKA.dto.StockAdjustmentRequest;
import java.net.URI;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/products")
public class ProductController {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final SaleRepository saleRepository;
    private final OwnerContext ownerContext;

    public ProductController(
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            SaleRepository saleRepository,
            OwnerContext ownerContext) {
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.saleRepository = saleRepository;
        this.ownerContext = ownerContext;
    }

    @GetMapping
    public Page<Product> getProducts(Pageable pageable) {
        return productRepository.findAllByShopId(ownerContext.currentShopId(), pageable);
    }

    @GetMapping("/{id}")
    public Product getProduct(@PathVariable Long id) {
        return findProduct(id);
    }

    @GetMapping("/low-stock")
    public Page<Product> getLowStockProducts(Pageable pageable) {
        return productRepository.findLowStockProducts(ownerContext.currentShopId(), pageable);
    }

    @GetMapping("/{id}/stock-movements")
    public Page<StockMovement> getStockMovements(@PathVariable Long id, Pageable pageable) {
        findProduct(id);
        return stockMovementRepository.findByProductIdAndProductShopIdOrderByCreatedAtDesc(
                id, ownerContext.currentShopId(), pageable);
    }

    @PostMapping
    @Transactional
    public Product createProduct(@RequestBody ProductRequest request) {
        ProductUnit unit = request == null || request.unit() == null ? ProductUnit.PIECE : request.unit();
        validateProduct(request, unit);
        ensureSkuAvailable(request.sku(), null);
        Product product = new Product();
        product.setShop(ownerContext.currentShop());
        applyRequest(product, request);
        Product savedProduct = productRepository.save(product);
        if (savedProduct.getQuantity().signum() > 0) {
            recordStockMovement(savedProduct, savedProduct.getQuantity(), "OPENING", "Opening stock");
        }
        return savedProduct;
    }

    @PutMapping("/{id}")
    @Transactional
    public Product updateProduct(@PathVariable Long id, @RequestBody ProductRequest request) {
        Long shopId = ownerContext.currentShopId();
        Product product = productRepository.findByIdForUpdateAndShopId(id, shopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        ProductUnit unit = request == null || request.unit() == null ? product.getUnit() : request.unit();
        validateProduct(request, unit);
        if (unit != product.getUnit()
                && (product.getQuantity().signum() > 0
                        || stockMovementRepository.existsByProductIdAndProductShopId(id, shopId)
                        || saleRepository.existsByItemsProductIdAndShopId(id, shopId))) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "A product unit cannot change after stock or sales history exists");
        }
        ensureSkuAvailable(request.sku(), id);
        BigDecimal previousQuantity = product.getQuantity();
        applyRequest(product, request);
        Product savedProduct = productRepository.save(product);
        BigDecimal stockChange = savedProduct.getQuantity().subtract(previousQuantity);
        if (stockChange.signum() != 0) {
            recordStockMovement(savedProduct, stockChange, "ADJUSTMENT", "Product stock updated");
        }
        return savedProduct;
    }

    @PostMapping("/{id}/stock-adjustments")
    @Transactional
    public Product adjustStock(@PathVariable Long id, @RequestBody StockAdjustmentRequest request) {
        if (request == null || request.quantityChange() == null || request.quantityChange().signum() == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "quantityChange must not be zero");
        }

        Product product = productRepository.findByIdForUpdateAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        if (!product.getUnit().acceptsQuantity(request.quantityChange())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Quantity must match the product unit and support at most 3 decimal places");
        }
        BigDecimal updatedQuantity = product.getQuantity().add(request.quantityChange());
        if (updatedQuantity.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Stock cannot be reduced below zero");
        }
        if (!product.getUnit().acceptsQuantity(updatedQuantity)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock quantity is too large");
        }

        product.setQuantity(updatedQuantity);
        Product savedProduct = productRepository.save(product);
        recordStockMovement(savedProduct, request.quantityChange(), "ADJUSTMENT", normalizeReason(
                request.reason(), "Manual stock adjustment"));
        return savedProduct;
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void deleteProduct(@PathVariable Long id) {
        Product product = findProduct(id);
        Long shopId = ownerContext.currentShopId();
        if (stockMovementRepository.existsByProductIdAndProductShopId(id, shopId)
                || saleRepository.existsByItemsProductIdAndShopId(id, shopId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Products with stock or sales history cannot be deleted");
        }
        productRepository.delete(product);
    }

    private Product findProduct(Long id) {
        return productRepository.findByIdAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    private void validateProduct(ProductRequest request, ProductUnit unit) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product name is required");
        }
        if (!unit.acceptsQuantity(request.quantity()) || request.quantity().signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Quantity must be zero or greater and match the selected product unit");
        }
        if (!unit.acceptsQuantity(request.lowStockThreshold()) || request.lowStockThreshold().signum() < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Low-stock threshold must match the selected product unit");
        }
        if (request.unitCost() == null || request.unitCost().signum() < 0
                || request.unitPrice() == null || request.unitPrice().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Product prices must be zero or greater");
        }
        if (!isValidImageUrl(request.imageUrl())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Image URL must be a valid HTTP or HTTPS URL");
        }
    }

    private void ensureSkuAvailable(String sku, Long productId) {
        if (sku == null || sku.isBlank()) {
            return;
        }
        boolean skuInUse = productId == null
                ? productRepository.existsBySkuAndShopId(sku.trim(), ownerContext.currentShopId())
                : productRepository.existsBySkuAndShopIdAndIdNot(
                        sku.trim(), ownerContext.currentShopId(), productId);
        if (skuInUse) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A product with that SKU already exists");
        }
    }

    private void applyRequest(Product product, ProductRequest request) {
        product.setName(request.name().trim());
        product.setSku(request.sku() == null || request.sku().isBlank() ? null : request.sku().trim());
        product.setCategory(request.category() == null || request.category().isBlank()
                ? null : request.category().trim());
        product.setQuantity(request.quantity());
        if (request.unit() != null) {
            product.setUnit(request.unit());
        }
        product.setUnitCost(request.unitCost());
        product.setUnitPrice(request.unitPrice());
        product.setLowStockThreshold(request.lowStockThreshold());
        product.setImageUrl(request.imageUrl() == null || request.imageUrl().isBlank()
                ? null : request.imageUrl().trim());
    }

    private boolean isValidImageUrl(String imageUrl) {
        if (imageUrl == null || imageUrl.isBlank()) {
            return true;
        }
        if (imageUrl.length() > 2048) {
            return false;
        }
        try {
            URI uri = URI.create(imageUrl.trim());
            return ("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null;
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }

    private void recordStockMovement(Product product, BigDecimal quantityChange, String movementType, String reason) {
        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setQuantityChange(quantityChange);
        movement.setQuantityAfter(product.getQuantity());
        movement.setMovementType(movementType);
        movement.setReason(reason);
        stockMovementRepository.save(movement);
    }

    private String normalizeReason(String reason, String defaultReason) {
        return reason == null || reason.isBlank() ? defaultReason : reason.trim();
    }
}
