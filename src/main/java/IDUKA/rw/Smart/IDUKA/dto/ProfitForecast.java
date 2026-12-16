package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;

public record ProfitForecast(
        boolean available,
        int horizonDays,
        BigDecimal projectedNetProfit,
        int dataMonths,
        String firstTrackedMonth,
        String method,
        String explanation) {
}
