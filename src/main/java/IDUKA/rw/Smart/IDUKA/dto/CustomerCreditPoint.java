package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record CustomerCreditPoint(
        Long customerId,
        String customerName,
        BigDecimal totalPurchases,
        BigDecimal outstandingCredit,
        BigDecimal creditLimit) {
}
