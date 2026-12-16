package IDUKA.rw.Smart.IDUKA.Service;

import IDUKA.rw.Smart.IDUKA.Model.Product;
import IDUKA.rw.Smart.IDUKA.Model.ProductUnit;
import IDUKA.rw.Smart.IDUKA.Repository.CustomerLoanRepository;
import IDUKA.rw.Smart.IDUKA.Repository.ProductRepository;
import IDUKA.rw.Smart.IDUKA.Repository.SaleRepository;
import IDUKA.rw.Smart.IDUKA.dto.AssistantChatMessage;
import IDUKA.rw.Smart.IDUKA.dto.AssistantChatRequest;
import IDUKA.rw.Smart.IDUKA.dto.AssistantChatResponse;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AssistantChatService {

    private static final int MAX_MESSAGE_LENGTH = 1200;
    private static final int MAX_HISTORY_MESSAGES = 12;
    private static final int MAX_PRODUCT_EXAMPLES = 10;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(110);
    private static final String SYSTEM_INSTRUCTIONS = """
            You are IDUKA, a helpful shop-management assistant for a Rwandan shop owner.
            Reply in the same language as the latest user message, using concise and practical wording.
            Use only the read-only shop snapshot and conversation provided. The snapshot contains aggregate
            shop figures and a short low-stock list, not customer identities. Do not invent missing figures.
            Distinguish sales, received payments, outstanding balances, expenses, and profit; do not call a
            balance or sales total profit. Forecasts are estimates. You have no tools and cannot change records.
            Never claim to have saved, edited, deleted, verified, or notified about an action. Direct the owner
            to the relevant IDUKA screen to make or verify changes. Do not provide official tax-compliance claims.
            """;

    private final ProductRepository productRepository;
    private final SaleRepository saleRepository;
    private final CustomerLoanRepository loanRepository;
    private final OwnerContext ownerContext;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final URI geminiChatUri;
    private final String apiKey;

    @Autowired
    public AssistantChatService(
            ProductRepository productRepository,
            SaleRepository saleRepository,
            CustomerLoanRepository loanRepository,
            OwnerContext ownerContext,
            ObjectMapper objectMapper,
            @Value("${iduka.ai.gemini.api-key:}") String apiKey,
            @Value("${iduka.ai.gemini.model:gemini-2.5-flash}") String model) {
        this(
                productRepository,
                saleRepository,
                loanRepository,
                ownerContext,
                objectMapper,
                apiKey,
                model,
                geminiChatUri(model));
    }

    AssistantChatService(
            ProductRepository productRepository,
            SaleRepository saleRepository,
            CustomerLoanRepository loanRepository,
            OwnerContext ownerContext,
            ObjectMapper objectMapper,
            String apiKey,
            String model,
            URI geminiChatUri) {
        this.productRepository = productRepository;
        this.saleRepository = saleRepository;
        this.loanRepository = loanRepository;
        this.ownerContext = ownerContext;
        this.objectMapper = objectMapper;
        if (model == null || !model.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("The Gemini model name is invalid.");
        }
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.geminiChatUri = geminiChatUri;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public AssistantChatResponse chat(AssistantChatRequest request) {
        validateRequest(request);
        if (apiKey.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "The Gemini API key is not configured. Set the GEMINI_API_KEY environment variable.");
        }
        Long shopId = ownerContext.currentShopId();
        String context = buildShopContext(shopId);
        List<Map<String, Object>> contents = buildContents(request);

        try {
            String requestJson = objectMapper.writeValueAsString(Map.of(
                    "systemInstruction", Map.of(
                            "parts", List.of(Map.of(
                                    "text", SYSTEM_INSTRUCTIONS + "\n\nShop snapshot:\n" + context))),
                    "contents", contents,
                    "generationConfig", Map.of("temperature", 0.2)));
            HttpRequest httpRequest = HttpRequest.newBuilder(geminiChatUri)
                    .timeout(REQUEST_TIMEOUT)
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                    .build();
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Gemini API returned HTTP " + response.statusCode()
                                + ". Check the API key, model availability, and quota.");
            }

            JsonNode payload = objectMapper.readTree(response.body());
            StringBuilder replyText = new StringBuilder();
            for (JsonNode part : payload.path("candidates").path(0).path("content").path("parts")) {
                if (part.hasNonNull("text")) {
                    replyText.append(part.path("text").asText());
                }
            }
            String reply = replyText.toString().trim();
            if (reply.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Gemini returned no text response. Please try again.");
            }
            return new AssistantChatResponse(reply);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw geminiServiceUnavailable();
        } catch (IOException exception) {
            throw geminiServiceUnavailable();
        }
    }

    private List<Map<String, Object>> buildContents(AssistantChatRequest request) {
        List<Map<String, Object>> contents = new ArrayList<>();
        if (request.history() != null) {
            for (AssistantChatMessage message : request.history()) {
                contents.add(geminiContent(
                        "assistant".equals(message.role()) ? "model" : "user",
                        message.content().trim()));
            }
        }
        contents.add(geminiContent("user", request.message().trim()));
        return contents;
    }

    private Map<String, Object> geminiContent(String role, String text) {
        return Map.of("role", role, "parts", List.of(Map.of("text", text)));
    }

    private String buildShopContext(Long shopId) {
        var lowStockPage = productRepository.findLowStockProducts(shopId, PageRequest.of(0, MAX_PRODUCT_EXAMPLES));
        String lowStockExamples = lowStockPage.getContent().stream()
                .map(this::formatLowStockProduct)
                .reduce((first, second) -> first + "; " + second)
                .orElse("none listed");

        return String.join("\n",
                "Date: " + LocalDate.now(),
                "Currency: RWF",
                "Product count: " + productRepository.countByShopId(shopId),
                "Stock by unit: pieces "
                        + productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.PIECE).toPlainString()
                        + ", kg " + productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.KG).toPlainString()
                        + ", liters " + productRepository.sumQuantityByShopIdAndUnit(shopId, ProductUnit.LTR).toPlainString(),
                "Low-stock product count: " + productRepository.countLowStockProducts(shopId),
                "Low-stock examples (up to " + MAX_PRODUCT_EXAMPLES + "): " + lowStockExamples,
                "Outstanding sale balance: RWF " + saleRepository.sumOutstandingBalance(shopId).toPlainString(),
                "Number of unpaid or partly paid sales: " + saleRepository.countOutstanding(shopId),
                "Outstanding customer-loan balance: RWF " + loanRepository.sumOutstandingBalance(shopId).toPlainString(),
                "Open customer loans: " + loanRepository.countOpenLoans(shopId));
    }

    private String formatLowStockProduct(Product product) {
        String name = product.getName()
                .replaceAll("[\\r\\n\\t]+", " ")
                .trim();
        if (name.length() > 80) {
            name = name.substring(0, 80);
        }
        return name + " (stock " + product.getQuantity() + " " + product.getUnit().name()
                + ", low-stock level " + product.getLowStockThreshold() + " " + product.getUnit().name() + ")";
    }

    private void validateRequest(AssistantChatRequest request) {
        if (request == null || request.message() == null || request.message().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enter a message for the assistant.");
        }
        if (request.message().length() > MAX_MESSAGE_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Assistant messages must be " + MAX_MESSAGE_LENGTH + " characters or fewer.");
        }
        if (request.history() == null) {
            return;
        }
        if (request.history().size() > MAX_HISTORY_MESSAGES) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The conversation history is too long. Start a new conversation and try again.");
        }
        for (AssistantChatMessage message : request.history()) {
            if (message == null
                    || message.role() == null
                    || !("user".equals(message.role()) || "assistant".equals(message.role()))
                    || message.content() == null
                    || message.content().isBlank()
                    || message.content().length() > MAX_MESSAGE_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "The conversation history contains an invalid message.");
            }
        }
    }

    private static URI geminiChatUri(String model) {
        if (model == null || !model.matches("[A-Za-z0-9._-]+")) {
            throw new IllegalArgumentException("The Gemini model name is invalid.");
        }
        return URI.create("https://generativelanguage.googleapis.com/v1beta/models/"
                + model + ":generateContent");
    }

    private ResponseStatusException geminiServiceUnavailable() {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Gemini API is unavailable. Check your network connection and Gemini API status.");
    }
}
