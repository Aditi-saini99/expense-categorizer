package com.aditi.expense_categorizer.service;

import com.aditi.expense_categorizer.entity.Category;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Arrays;

@Service
@Slf4j
public class CategorizationService {

    private final ChatClient chatClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CategorizationService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    public record CategoryResult(Category category, double confidence) {}

    public CategoryResult categorize(String description) {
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