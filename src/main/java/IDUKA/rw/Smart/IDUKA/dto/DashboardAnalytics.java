package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record DashboardAnalytics(
        long productCount,
        BigDecimal piecesInStock,
        BigDecimal kilogramsInStock,
        BigDecimal litersInStock,
        BigDecimal inventoryCostValue,
        BigDecimal inventoryRetailValue,
        BigDecimal potentialGrossMarginValue,
        long lowStockProductCount,
        BigDecimal customerCreditOutstanding,
        BigDecimal customerLoanPaymentsReceived,
        long openLoanCount,
        long openSaleCount,
        BigDecimal interestRevenue,
        String topCustomerName,
        BigDecimal topCustomerPurchases) {
}
