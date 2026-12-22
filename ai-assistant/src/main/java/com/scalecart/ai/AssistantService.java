package com.scalecart.ai;

import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Catalog-only assistant. When an LLM is enabled it answers strictly from catalog context;
 * with no key, on any LLM error, or for questions the catalog cannot answer, it falls back
 * to keyword matching over the catalog or says it does not know. It never invents products or prices.
 */
@Service
public class AssistantService {
    private static final Logger log = LoggerFactory.getLogger(AssistantService.class);
    static final String DONT_KNOW = "I don't know — I can only answer questions about products in the ScaleCart catalog. Try asking about a product name or category.";

    private static final Set<String> STOP_WORDS = Set.of(
        "the", "and", "for", "with", "from", "this", "that", "are", "you",
        "how", "much", "what", "when", "where", "can", "pro", "mini", "new",
        "set", "kit", "all", "get", "any", "has", "have", "about", "tell"
    );

    private final CatalogClient catalog;
    private final ObjectProvider<ChatClient> chatClient;
    private final boolean aiEnabled;

    public AssistantService(
        CatalogClient catalog,
        ObjectProvider<ChatClient> chatClient,
        @Value("${scalecart.ai.enabled:false}") boolean aiEnabled
    ) {
        this.catalog = catalog;
        this.chatClient = chatClient;
        this.aiEnabled = aiEnabled;
    }

    public record Answer(String answer, String source) {}

    public Answer ask(String question) {
        List<CatalogClient.Product> products;
        try {
            products = catalog.listProducts();
        } catch (Exception e) {
            log.warn("Catalog fetch failed: {}", e.getMessage());
            return new Answer(DONT_KNOW, "fallback");
        }
        if (aiEnabled) {
            ChatClient client = chatClient.getIfAvailable();
            if (client != null) {
                try {
                    String context = products.stream()
                        .map(this::formatProductLine)
                        .reduce("", (a, b) -> a + b + "\n");
                    String reply = client.prompt()
                        .system("You are the ScaleCart shopping assistant. Answer ONLY from this catalog; if the catalog does not contain the answer, say you don't know. Never invent products, prices or stock.\nCatalog:\n" + context)
                        .user(question)
                        .call()
                        .content();
                    if (reply != null && !reply.isBlank()) {
                        return new Answer(reply.trim(), "llm");
                    }
                } catch (Exception e) {
                    log.warn("LLM call failed, using catalog fallback: {}", e.getMessage());
                }
            }
        }
        return new Answer(keywordAnswer(question, products), "catalog");
    }

    String keywordAnswer(String question, List<CatalogClient.Product> products) {
        String q = question.toLowerCase(Locale.ROOT);
        Set<String> queryWords = tokenize(q);
        List<CatalogClient.Product> matches = products.stream()
            .filter(p -> matchesProduct(q, queryWords, p))
            .toList();
        if (matches.isEmpty()) {
            return DONT_KNOW;
        }
        StringBuilder sb = new StringBuilder("From the catalog:\n");
        matches.stream().limit(10).forEach(p -> sb.append(formatProductLine(p)).append("\n"));
        return sb.toString().trim();
    }

    private boolean matchesProduct(String lowerQuestion, Set<String> queryWords, CatalogClient.Product p) {
        String name = safeLower(p.name());
        String category = safeLower(p.category());
        if (!name.isEmpty() && lowerQuestion.contains(name)) {
            return true;
        }
        if (!category.isEmpty() && queryWords.contains(category)) {
            return true;
        }
        return tokenize(name).stream()
            .anyMatch(w -> w.length() > 2 && !STOP_WORDS.contains(w) && queryWords.contains(w));
    }

    private String formatProductLine(CatalogClient.Product p) {
        StringBuilder sb = new StringBuilder("- ")
            .append(p.name() == null ? "" : p.name())
            .append(" (").append(p.category() == null ? "" : p.category()).append(") — ")
            .append(p.price());
        if (p.description() != null && !p.description().isBlank()) {
            sb.append(": ").append(p.description());
        }
        return sb.toString();
    }

    private static Set<String> tokenize(String text) {
        if (text == null || text.isBlank()) {
            return Set.of();
        }
        String[] parts = text.split("[^\\p{Alnum}]+");
        Set<String> words = new HashSet<>();
        for (String part : parts) {
            if (!part.isBlank()) {
                words.add(part);
            }
        }
        return words;
    }

    private static String safeLower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT).trim();
    }
}
