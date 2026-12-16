package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record MonthlyFinancePoint(
        String month,
        BigDecimal salesRevenue,
        BigDecimal costOfGoodsSold,
        BigDecimal grossProfit,
        BigDecimal interestRevenue,
        BigDecimal operatingExpenses,
        BigDecimal netProfit,
        BigDecimal outstandingCredit) {
}
