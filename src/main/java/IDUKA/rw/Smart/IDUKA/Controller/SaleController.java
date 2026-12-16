package IDUKA.rw.Smart.IDUKA.Controller;

import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.SaleItem;
import IDUKA.rw.Smart.IDUKA.Model.StockMovement;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.Repository.StockMovementRepository;
import IDUKA.rw.Smart.IDUKA.Service.OwnerContext;
import IDUKA.rw.Smart.IDUKA.Service.CustomerService;
import IDUKA.rw.Smart.IDUKA.Service.PaymentService;
import IDUKA.rw.Smart.IDUKA.dto.PaymentRequest;
import IDUKA.rw.Smart.IDUKA.dto.SaleItemRequest;
import IDUKA.rw.Smart.IDUKA.dto.SaleRequest;
import java.math.BigDecimal;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/sales")
public class SaleController {

    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final PaymentService paymentService;
    private final OwnerContext ownerContext;
    private final CustomerService customerService;

    public SaleController(
            SaleRepository saleRepository,
            ProductRepository productRepository,
            StockMovementRepository stockMovementRepository,
            PaymentService paymentService,
            OwnerContext ownerContext,
            CustomerService customerService) {
        this.saleRepository = saleRepository;
        this.productRepository = productRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.paymentService = paymentService;
        this.ownerContext = ownerContext;
        this.customerService = customerService;
    }

    @GetMapping
    public Page<Sale> getSales(Pageable pageable) {
        return saleRepository.findAllByShopIdOrderByCreatedAtDesc(ownerContext.currentShopId(), pageable);
    }

    @GetMapping("/outstanding")
    public Page<Sale> getOutstandingSales(Pageable pageable) {
        return saleRepository.findOutstandingByShopId(ownerContext.currentShopId(), pageable);
    }

    @GetMapping("/{id}")
    public Sale getSale(@PathVariable Long id) {
        return findSale(id);
    }

    @PostMapping
    @Transactional
    public Sale createSale(@RequestBody SaleRequest request) {
        Map<Long, BigDecimal> quantities = validateAndGroupItems(request);
        Sale sale = new Sale();
        sale.setShop(ownerContext.currentShop());
        sale.setCustomerName(request.customerName() == null || request.customerName().isBlank()
                ? null : request.customerName().trim());
        sale.setCustomerPhone(request.customerPhone() == null || request.customerPhone().isBlank()
                ? null : request.customerPhone().trim());
        sale.setCustomer(customerService.findOrCreate(
                ownerContext.currentShop(), request.customerName(), request.customerPhone()));

        BigDecimal total = BigDecimal.ZERO;
        Map<Long, Product> products = new TreeMap<>();
        for (Map.Entry<Long, BigDecimal> entry : quantities.entrySet()) {
            Product product = productRepository.findByIdForUpdateAndShopId(
                            entry.getKey(), ownerContext.currentShopId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
            if (!product.getUnit().acceptsQuantity(entry.getValue())) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Sale quantity must match the product unit");
            }
            if (entry.getValue().compareTo(product.getQuantity()) > 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, "Insufficient stock for product " + product.getId());
            }

            SaleItem item = new SaleItem();
            item.setProduct(product);
            item.setQuantity(entry.getValue());
            item.setUnitPrice(product.getUnitPrice());
            item.setUnitCost(product.getUnitCost());
            sale.addItem(item);
            total = total.add(item.getLineTotal());
            products.put(entry.getKey(), product);
        }

        sale.setTotalAmount(total);
        Sale savedSale = saleRepository.save(sale);
        for (Map.Entry<Long, BigDecimal> entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            BigDecimal quantity = entry.getValue();
            product.setQuantity(product.getQuantity().subtract(quantity));
            productRepository.save(product);

            StockMovement movement = new StockMovement();
            movement.setProduct(product);
            movement.setQuantityChange(quantity.negate());
            movement.setQuantityAfter(product.getQuantity());
            movement.setMovementType("SALE");
            movement.setReason("Sale " + savedSale.getId());
            stockMovementRepository.save(movement);
        }
        return savedSale;
    }

    @PostMapping("/{id}/payments")
    public Sale recordPayment(@PathVariable Long id, @RequestBody PaymentRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment details are required");
        }
        return paymentService.recordSalePayment(
                id, request.amount(), request.method(), request.reference(), request.notes());
    }

    private Sale findSale(Long id) {
        return saleRepository.findByIdAndShopId(id, ownerContext.currentShopId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sale not found"));
    }

    private Map<Long, BigDecimal> validateAndGroupItems(SaleRequest request) {
        if (request == null || request.items() == null || request.items().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A sale must contain at least one product");
        }

        Map<Long, BigDecimal> quantities = new TreeMap<>();
        for (SaleItemRequest item : request.items()) {
            if (item == null || item.productId() == null || item.productId() <= 0
                    || !ProductUnit.KG.acceptsQuantity(item.quantity()) || item.quantity().signum() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Each sale item needs a productId and positive quantity");
            }
            BigDecimal combinedQuantity = quantities.getOrDefault(item.productId(), BigDecimal.ZERO)
                    .add(item.quantity());
            if (!ProductUnit.KG.acceptsQuantity(combinedQuantity)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sale quantity is too large");
            }
            quantities.put(item.productId(), combinedQuantity);
        }
        return quantities;
    }
}
