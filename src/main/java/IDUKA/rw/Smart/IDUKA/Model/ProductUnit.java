package IDUKA.rw.Smart.IDUKA.Model;

import java.math.BigDecimal;

public enum ProductUnit {
    PIECE,
    KG,
    LTR;

    public boolean acceptsQuantity(BigDecimal quantity) {
        if (quantity == null) {
            return false;
        }
        BigDecimal normalized = quantity.stripTrailingZeros();
        return Math.max(0, normalized.scale()) <= 3
                && normalized.precision() - normalized.scale() <= 16
                && (this != PIECE || normalized.scale() <= 0);
    }
}
