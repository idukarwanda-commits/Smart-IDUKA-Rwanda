package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LoanRequest(
        String customerName,
        String customerPhone,
        BigDecimal amount,
        LocalDate dueDate,
        String notes) {
}
