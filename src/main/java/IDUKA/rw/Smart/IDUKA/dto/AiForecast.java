package IDUKA.rw.Smart.IDUKA.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record AiForecast(
        boolean demandAvailable,
        boolean salesAvailable,
        boolean profitAvailable,
        String status,
        String profitStatus,
        int historyDays,
        int forecastDays,
        LocalDate generatedOn,
        String model,
        BigDecimal predictedSalesRevenue,
        BigDecimal predictedNetProfit,
        List<ProductDemandForecast> productDemand) {
}
