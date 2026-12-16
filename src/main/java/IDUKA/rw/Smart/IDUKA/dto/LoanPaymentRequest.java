package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record LoanPaymentRequest(BigDecimal amount, String method, String reference, String notes) {

    public LoanPaymentRequest(BigDecimal amount) {
        this(amount, null, null, null);
    }
}
