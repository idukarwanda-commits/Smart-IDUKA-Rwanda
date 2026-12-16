package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;
import java.util.List;

public record FinancialTrends(
        List<MonthlyFinancePoint> history,
        BigDecimal currentOutstandingCredit,
        List<CustomerCreditPoint> customerCreditPoints,
        List<CreditWarning> creditWarnings,
        ProfitForecast profitForecast,
        boolean historicalCostsApproximate,
        boolean creditHistoryApproximate) {
}
