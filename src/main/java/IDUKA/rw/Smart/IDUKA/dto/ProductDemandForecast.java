package IDUKA.rw.Smart.IDUKA.dto;

import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import java.math.BigDecimal;

public record ProductDemandForecast(
        Long productId,
        String productName,
        ProductUnit unit,
        BigDecimal currentStock,
        BigDecimal predictedDemand,
        BigDecimal suggestedRestockQuantity) {
}
