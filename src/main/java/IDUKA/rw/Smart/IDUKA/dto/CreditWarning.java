package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;
import java.util.List;

public record CreditWarning(
        Long customerId,
        String customerName,
        BigDecimal outstandingCredit,
        BigDecimal creditLimit,
        List<String> reasons) {
}
