package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(String description, String category, BigDecimal amount, LocalDate incurredOn) {
}
