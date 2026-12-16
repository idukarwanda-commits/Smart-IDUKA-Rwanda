package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record PaymentRequest(
        BigDecimal amount,
        String method,
        String reference,
        String notes) {
}
