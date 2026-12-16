package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.Expense;
import IDUKA.rw.Smart.IDUKA.Model.Payment;
import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Model.Sale;
import IDUKA.rw.Smart.IDUKA.Model.SaleItem;
import IDUKA.rw.Smart.IDUKA.Repository.ExpenseRepository;
import IDUKA.rw.Smart.IDUKA.Repository.PaymentRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.dto.AiForecast;
import IDUKA.rw.Smart.IDUKA.dto.ProductDemandForecast;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.deeplearning4j.nn.conf.MultiLayerConfiguration;
import org.deeplearning4j.nn.conf.NeuralNetConfiguration;
import org.deeplearning4j.nn.conf.layers.DenseLayer;
import org.deeplearning4j.nn.conf.layers.OutputLayer;
import org.deeplearning4j.nn.multilayer.MultiLayerNetwork;
import org.nd4j.linalg.activations.Activation;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.dataset.DataSet;
import org.nd4j.linalg.factory.Nd4j;
import org.nd4j.linalg.learning.config.Adam;
import org.nd4j.linalg.lossfunctions.LossFunctions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AiForecastService {

    private static final int FORECAST_DAYS = 30;
    private static final int HISTORY_DAYS = 365;
    private static final int MIN_HISTORY_DAYS = 180;
    private static final int MIN_SALE_ITEMS = 20;
    private static final int INPUT_DAYS = 7;
    private static final int INPUT_SIZE = INPUT_DAYS + 2;
    private static final int TRAINING_EPOCHS = 80;
    private static final String MODEL_NAME = "MULTILAYER_PERCEPTRON_3_HIDDEN_LAYERS";
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final ExpenseRepository expenseRepository;
    private final PaymentRepository paymentRepository;
    private final OwnerContext ownerContext;

    public AiForecastService(
            SaleRepository saleRepository,
            ProductRepository productRepository,
            ExpenseRepository expenseRepository,
            PaymentRepository paymentRepository,
            OwnerContext ownerContext) {
        this.saleRepository = saleRepository;
        this.productRepository = productRepository;
        this.expenseRepository = expenseRepository;
        this.paymentRepository = paymentRepository;
        this.ownerContext = ownerContext;
    }

    @Transactional(readOnly = true)
    public AiForecast getForecast() {
        Long shopId = ownerContext.currentShopId();
        LocalDate today = LocalDate.now();
        LocalDate historyStart = today.minusDays(HISTORY_DAYS - 1L);
        int seriesDays = HISTORY_DAYS;
        double[] salesRevenue = new double[seriesDays];
        double[] grossProfit = new double[seriesDays];
        Map<Long, Product> productsById = new LinkedHashMap<>();
        Map<Long, double[]> productDemand = new LinkedHashMap<>();
        for (Product product : productRepository.findAllByShopIdOrderByNameAsc(shopId)) {
            productsById.put(product.getId(), product);
            productDemand.put(product.getId(), new double[seriesDays]);
        }

        List<Sale> sales = saleRepository.findAllForAiForecastByShopIdSince(
                shopId, historyStart.atStartOfDay());
        int saleItemCount = 0;
        Set<LocalDate> activeSaleDays = new HashSet<>();
        LocalDate firstSaleDate = null;
        for (Sale sale : sales) {
            LocalDate saleDate = sale.getCreatedAt().toLocalDate();
            int dayIndex = dayIndex(historyStart, saleDate);
            if (dayIndex < 0 || dayIndex >= seriesDays) {
                continue;
            }
            salesRevenue[dayIndex] += sale.getTotalAmount().doubleValue();
            boolean hasRecordedItem = false;
            for (SaleItem item : sale.getItems()) {
                Long productId = item.getProductId();
                double[] demand = productDemand.get(productId);
                if (demand == null) {
                    continue;
                }
                saleItemCount++;
                activeSaleDays.add(saleDate);
                hasRecordedItem = true;
                demand[dayIndex] += item.getQuantity().doubleValue();
                BigDecimal unitCost = item.getUnitCost() == null
                        ? item.getProduct().getUnitCost()
                        : item.getUnitCost();
                grossProfit[dayIndex] += item.getUnitPrice().subtract(unitCost)
                        .multiply(item.getQuantity())
                        .doubleValue();
            }
            if (hasRecordedItem) {
                firstSaleDate = firstSaleDate == null || saleDate.isBefore(firstSaleDate)
                        ? saleDate
                        : firstSaleDate;
            }
        }

        List<Expense> expenses = expenseRepository.findAllByShopIdAndIncurredOnBetweenOrderByIncurredOnAsc(
                shopId, historyStart, today);
        double[] netProfit = Arrays.copyOf(grossProfit, grossProfit.length);
        LocalDate firstExpenseDate = null;
        LocalDate latestExpenseDate = null;
        for (Expense expense : expenses) {
            int dayIndex = dayIndex(historyStart, expense.getIncurredOn());
            if (dayIndex >= 0 && dayIndex < seriesDays) {
                netProfit[dayIndex] -= expense.getAmount().doubleValue();
                firstExpenseDate = firstExpenseDate == null || expense.getIncurredOn().isBefore(firstExpenseDate)
                        ? expense.getIncurredOn()
                        : firstExpenseDate;
                latestExpenseDate = latestExpenseDate == null || expense.getIncurredOn().isAfter(latestExpenseDate)
                        ? expense.getIncurredOn()
                        : latestExpenseDate;
            }
        }
        List<Payment> interestPayments = paymentRepository
                .findAllByShopIdAndRevenueTypeAndPaidAtGreaterThanEqualOrderByPaidAtAsc(
                        shopId, Payment.INTEREST_REVENUE, historyStart.atStartOfDay());
        for (Payment payment : interestPayments) {
            LocalDate paymentDate = payment.getPaidAt().toLocalDate();
            int dayIndex = dayIndex(historyStart, paymentDate);
            if (dayIndex >= 0 && dayIndex < seriesDays) {
                netProfit[dayIndex] += payment.getAmount().doubleValue();
            }
        }

        int historyDays = firstSaleDate == null
                ? 0
                : (int) ChronoUnit.DAYS.between(firstSaleDate, today) + 1;
        boolean salesHistoryReady = historyDays >= MIN_HISTORY_DAYS
                && saleItemCount >= MIN_SALE_ITEMS
                && activeSaleDays.size() >= MIN_SALE_ITEMS;
        if (!salesHistoryReady) {
            return unavailableForecast(
                    today,
                    historyDays,
                    productsById,
                    "INSUFFICIENT_SALES_HISTORY",
                    "INSUFFICIENT_SALES_HISTORY");
        }

        List<TrainingExample> demandExamples = new ArrayList<>();
        for (double[] demand : productDemand.values()) {
            if (hasPositiveValue(demand)) {
                addTrainingExamples(demandExamples, demand, historyStart);
            }
        }
        MultiLayerNetwork demandModel = train(demandExamples);
        List<ProductDemandForecast> demandForecasts = new ArrayList<>();
        for (Product product : productsById.values()) {
            double[] dailyDemand = productDemand.get(product.getId());
            double predictedDemand = 0;
            if (hasPositiveValue(dailyDemand)) {
                predictedDemand = sum(forecast(demandModel, dailyDemand, historyStart));
            }
            BigDecimal roundedDemand = quantity(predictedDemand);
            BigDecimal suggestedRestock = roundedDemand.subtract(product.getQuantity())
                    .max(ZERO)
                    .setScale(3, RoundingMode.HALF_UP);
            demandForecasts.add(new ProductDemandForecast(
                    product.getId(),
                    product.getName(),
                    product.getUnit(),
                    product.getQuantity(),
                    roundedDemand,
                    suggestedRestock));
        }

        MultiLayerNetwork salesModel = trainExamples(salesRevenue, historyStart);
        BigDecimal predictedRevenue = money(sum(forecast(salesModel, salesRevenue, historyStart)));
        int expenseHistoryDays = firstExpenseDate == null
                ? 0
                : (int) ChronoUnit.DAYS.between(firstExpenseDate, today) + 1;
        boolean expenseHistoryReady = expenseHistoryDays >= MIN_HISTORY_DAYS
                && latestExpenseDate != null
                && !latestExpenseDate.isBefore(today.minusDays(90));
        BigDecimal predictedProfit = null;
        String profitStatus = "INSUFFICIENT_EXPENSE_HISTORY";
        if (expenseHistoryReady) {
            MultiLayerNetwork profitModel = trainExamples(netProfit, historyStart);
            predictedProfit = money(sum(forecast(profitModel, netProfit, historyStart)));
            profitStatus = "READY";
        }

        return new AiForecast(
                true,
                true,
                expenseHistoryReady,
                "READY",
                profitStatus,
                historyDays,
                FORECAST_DAYS,
                today,
                MODEL_NAME,
                predictedRevenue,
                predictedProfit,
                demandForecasts);
    }

    private AiForecast unavailableForecast(
            LocalDate today,
            int historyDays,
            Map<Long, Product> products,
            String status,
            String profitStatus) {
        return new AiForecast(
                false,
                false,
                false,
                status,
                profitStatus,
                historyDays,
                FORECAST_DAYS,
                today,
                MODEL_NAME,
                null,
                null,
                products.values().stream()
                        .map(product -> new ProductDemandForecast(
                                product.getId(),
                                product.getName(),
                                product.getUnit(),
                                product.getQuantity(),
                                ZERO.setScale(3, RoundingMode.HALF_UP),
                                ZERO.setScale(3, RoundingMode.HALF_UP)))
                        .toList());
    }

    private MultiLayerNetwork trainExamples(double[] series, LocalDate historyStart) {
        List<TrainingExample> examples = new ArrayList<>();
        addTrainingExamples(examples, series, historyStart);
        return train(examples);
    }

    private void addTrainingExamples(List<TrainingExample> examples, double[] series, LocalDate historyStart) {
        double scale = Arrays.stream(series)
                .map(value -> Math.log1p(Math.abs(value)))
                .max()
                .orElse(0);
        scale = Math.max(1, scale);
        for (int targetIndex = INPUT_DAYS; targetIndex < series.length; targetIndex++) {
            examples.add(new TrainingExample(
                    features(series, targetIndex, historyStart, scale),
                    (float) (transform(series[targetIndex]) / scale)));
        }
    }

    private MultiLayerNetwork train(List<TrainingExample> examples) {
        if (examples.isEmpty()) {
            throw new IllegalStateException("AI forecasting requires at least one non-zero training sequence.");
        }
        float[][] input = new float[examples.size()][INPUT_SIZE];
        float[][] labels = new float[examples.size()][1];
        for (int index = 0; index < examples.size(); index++) {
            TrainingExample example = examples.get(index);
            input[index] = example.features();
            labels[index][0] = example.label();
        }
        DataSet trainingData = new DataSet(Nd4j.create(input), Nd4j.create(labels));
        MultiLayerConfiguration configuration = new NeuralNetConfiguration.Builder()
                .seed(42)
                .updater(new Adam(0.005))
                .l2(0.0001)
                .list()
                .layer(new DenseLayer.Builder().nIn(INPUT_SIZE).nOut(32).activation(Activation.RELU).build())
                .layer(new DenseLayer.Builder().nIn(32).nOut(16).activation(Activation.RELU).build())
                .layer(new DenseLayer.Builder().nIn(16).nOut(8).activation(Activation.RELU).build())
                .layer(new OutputLayer.Builder(LossFunctions.LossFunction.MSE)
                        .nIn(8)
                        .nOut(1)
                        .activation(Activation.IDENTITY)
                        .build())
                .build();
        MultiLayerNetwork network = new MultiLayerNetwork(configuration);
        network.init();
        for (int epoch = 0; epoch < TRAINING_EPOCHS; epoch++) {
            network.fit(trainingData);
        }
        return network;
    }

    private double[] forecast(MultiLayerNetwork model, double[] history, LocalDate historyStart) {
        double scale = Arrays.stream(history)
                .map(value -> Math.log1p(Math.abs(value)))
                .max()
                .orElse(0);
        double[] extended = Arrays.copyOf(history, history.length + FORECAST_DAYS);
        for (int targetIndex = history.length; targetIndex < extended.length; targetIndex++) {
            float[] features = features(extended, targetIndex, historyStart, scale);
            INDArray output = model.output(Nd4j.create(features).reshape(1, INPUT_SIZE), false);
            double normalizedPrediction = output.getDouble(0);
            extended[targetIndex] = inverseTransform(normalizedPrediction * scale);
        }
        return Arrays.copyOfRange(extended, history.length, extended.length);
    }

    private float[] features(double[] series, int targetIndex, LocalDate historyStart, double scale) {
        float[] features = new float[INPUT_SIZE];
        for (int lag = 0; lag < INPUT_DAYS; lag++) {
            double value = series[targetIndex - INPUT_DAYS + lag];
            features[lag] = scale == 0 ? 0 : (float) (transform(value) / scale);
        }
        LocalDate targetDate = historyStart.plusDays(targetIndex);
        double weekdayAngle = 2 * Math.PI * (targetDate.getDayOfWeek().getValue() - 1) / 7;
        features[INPUT_DAYS] = (float) Math.sin(weekdayAngle);
        features[INPUT_DAYS + 1] = (float) Math.cos(weekdayAngle);
        return features;
    }

    private boolean hasPositiveValue(double[] series) {
        return Arrays.stream(series).anyMatch(value -> value > 0);
    }

    private double transform(double value) {
        return Math.copySign(Math.log1p(Math.abs(value)), value);
    }

    private double inverseTransform(double value) {
        return Math.copySign(Math.expm1(Math.abs(value)), value);
    }

    private int dayIndex(LocalDate historyStart, LocalDate date) {
        return (int) ChronoUnit.DAYS.between(historyStart, date);
    }

    private double sum(double[] values) {
        return Arrays.stream(values).sum();
    }

    private BigDecimal money(double amount) {
        return BigDecimal.valueOf(amount).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal quantity(double amount) {
        return BigDecimal.valueOf(Math.max(0, amount)).setScale(3, RoundingMode.HALF_UP);
    }

    private record TrainingExample(float[] features, float label) {
    }
}
