package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record SaleItemRequest(Long productId, BigDecimal quantity) {

    public SaleItemRequest(Long productId, Integer quantity) {
        this(productId, quantity == null ? null : BigDecimal.valueOf(quantity));
    }
}
