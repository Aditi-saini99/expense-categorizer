package com.aditi.expense_categorizer.service;

import com.aditi.expense_categorizer.entity.Category;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Map;
import java.util.List;

@Service
@Slf4j
public class CategorizationService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${app.categorization.use-ai:false}")
    private boolean useAi;

    private static final Map<Category, List<String>> KEYWORD_MAP = Map.of(
            Category.FOOD, List.of("restaurant", "pizza", "burger", "coffee", "lunch", "dinner", "breakfast", "food", "eat", "meal", "grocery", "supermarket", "swiggy", "zomato", "uber eats", "starbucks", "mcdonalds", "kfc"),
            Category.TRANSPORT, List.of("uber", "lyft", "taxi", "cab", "bus", "metro", "train", "fuel", "gas", "petrol", "parking", "toll", "ola", "rapido"),
            Category.ENTERTAINMENT, List.of("movie", "netflix", "spotify", "game", "concert", "theater", "cinema", "youtube", "disney", "hulu", "prime video"),
            Category.UTILITIES, List.of("electric", "water", "internet", "wifi", "phone", "mobile", "recharge", "bill", "gas bill", "broadband"),
            Category.SHOPPING, List.of("amazon", "flipkart", "mall", "clothes", "shoes", "electronics", "myntra", "shop", "store", "purchase"),
            Category.HEALTH, List.of("hospital", "doctor", "medicine", "pharmacy", "gym", "medical", "clinic", "dental", "health", "insurance"),
            Category.EDUCATION, List.of("course", "book", "udemy", "coursera", "tuition", "school", "college", "university", "tutorial", "training"),
            Category.TRAVEL, List.of("flight", "hotel", "airbnb", "booking", "trip", "travel", "vacation", "resort", "airline", "makemytrip"),
            Category.HOUSING, List.of("rent", "mortgage", "maintenance", "repair", "furniture", "home", "apartment", "house", "plumber", "electrician")
    );

    public CategorizationService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public record CategoryResult(Category category, double confidence) {}

    public CategoryResult categorize(String description) {
        if (useAi) {
            return categorizeWithAi(description);
        }
        return categorizeWithKeywords(description);
    }

    private CategoryResult categorizeWithKeywords(String description) {
        String lower = description.toLowerCase();

        for (Map.Entry<Category, List<String>> entry : KEYWORD_MAP.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (lower.contains(keyword)) {
                    log.info("Keyword match: '{}' -> {} (matched '{}')", description, entry.getKey(), keyword);
                    return new CategoryResult(entry.getKey(), 0.8);
                }
            }
        }

        log.info("No keyword match for '{}'. Defaulting to OTHER.", description);
        return new CategoryResult(Category.OTHER, 0.5);
    }

    private CategoryResult categorizeWithAi(String description) {
        String categories = String.join(", ",
                Arrays.stream(Category.values())
                        .map(Enum::name)
                        .toList());

        String prompt = """
                Categorize this expense and respond ONLY with a JSON object.
                No explanation, no markdown, just the JSON.

                Expense: "%s"

                Valid categories: %s

                Respond with: {"category": "<CATEGORY>", "confidence": <0.0 to 1.0>}
                """.formatted(description, categories);

        String response = chatClient.prompt()
                .user(prompt)
                .call()
                .content();

        return parseResponse(response);
    }

    private CategoryResult parseResponse(String response) {
        try {
            JsonNode node = objectMapper.readTree(response);
            Category category = Category.valueOf(
                    node.get("category").asText().toUpperCase());
            double confidence = node.get("confidence").asDouble();
            return new CategoryResult(category, confidence);
        } catch (Exception e) {
            log.warn("Failed to parse AI response: '{}'. Defaulting to OTHER.", response, e);
            return new CategoryResult(Category.OTHER, 0.0);
        }
    }
}