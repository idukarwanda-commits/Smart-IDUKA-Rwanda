package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PeriodSummary(
        SummaryPeriod period,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal salesRevenue,
        BigDecimal outstandingFromPeriod,
        BigDecimal currentOutstandingBalance,
        BigDecimal costOfGoodsSold,
        BigDecimal grossProfit,
        BigDecimal expenses,
        BigDecimal interestRevenue,
        BigDecimal netProfit,
        long productCount,
        long lowStockProductCount,
        BigDecimal currentInventoryRetailValue,
        BigDecimal piecesInStock,
        BigDecimal kilogramsInStock,
        BigDecimal litersInStock) {
}
