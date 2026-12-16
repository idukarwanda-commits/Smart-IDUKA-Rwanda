package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record StockAdjustmentRequest(BigDecimal quantityChange, String reason) {

    public StockAdjustmentRequest(Integer quantityChange, String reason) {
        this(quantityChange == null ? null : BigDecimal.valueOf(quantityChange), reason);
    }

    public StockAdjustmentRequest(BigDecimal quantityChange) {
        this(quantityChange, null);
    }

    public StockAdjustmentRequest(Integer quantityChange) {
        this(quantityChange, null);
    }
}
