package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record CustomerSummary(
        Long customerId,
        String name,
        String phone,
        BigDecimal totalPurchases,
        BigDecimal outstandingCredit,
        BigDecimal creditLimit,
        long transactionCount) {
}
