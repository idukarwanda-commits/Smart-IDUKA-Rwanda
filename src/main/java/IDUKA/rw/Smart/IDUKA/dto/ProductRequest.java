package IDUKA.rw.Smart.IDUKA.dto;

import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import java.math.BigDecimal;

public record ProductRequest(
        String name,
        String sku,
        String category,
        BigDecimal quantity,
        BigDecimal unitCost,
        BigDecimal unitPrice,
        BigDecimal lowStockThreshold,
        String imageUrl,
        ProductUnit unit) {

    public ProductRequest(
            String name,
            String sku,
            String category,
            BigDecimal quantity,
            BigDecimal unitCost,
            BigDecimal unitPrice,
            BigDecimal lowStockThreshold,
            String imageUrl) {
        this(name, sku, category, quantity, unitCost, unitPrice, lowStockThreshold, imageUrl, null);
    }

    public ProductRequest(
            String name,
            String sku,
            String category,
            Integer quantity,
            BigDecimal unitCost,
            BigDecimal unitPrice,
            Integer lowStockThreshold,
            String imageUrl) {
        this(
                name,
                sku,
                category,
                quantity == null ? null : BigDecimal.valueOf(quantity),
                unitCost,
                unitPrice,
                lowStockThreshold == null ? null : BigDecimal.valueOf(lowStockThreshold),
                imageUrl,
                null);
    }

    public ProductRequest(
            String name,
            String sku,
            String category,
            Integer quantity,
            BigDecimal unitCost,
            BigDecimal unitPrice,
            Integer lowStockThreshold) {
        this(name, sku, category, quantity, unitCost, unitPrice, lowStockThreshold, null);
    }
}
