package com.scalecart.ai;

import java.util.List;
import java.util.Locale;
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
    private final CatalogClient catalog;
    private final ObjectProvider<ChatClient> chatClient;
    private final boolean aiEnabled;
    public AssistantService(CatalogClient catalog, ObjectProvider<ChatClient> chatClient, @Value("${scalecart.ai.enabled:false}") boolean aiEnabled) {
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
                    String context = products.stream().map(p -> "- " + p.name() + " (" + p.category() + ") price " + p.price() + ": " + p.description()).reduce("",(a, b) -> a + b + "\n");
                    String reply = client.prompt().system("You are the ScaleCart shopping assistant. Answer ONLY from this catalog; if the catalog does not contain the answer, say you don't know. Never invent products, prices or stock.\nCatalog:\n" + context).user(question).call().content();
                    if (reply != null && !reply.isBlank()) return new Answer(reply.trim(), "llm");
                } catch (Exception e) {
                    log.warn("LLM call failed, using catalog fallback: {}", e.getMessage());
                }
            }
        }
        return new Answer(keywordAnswer(question, products), "catalog");
    }
    String keywordAnswer(String question, List<CatalogClient.Product> products) {
        String q = question.toLowerCase(Locale.ROOT);
        List<CatalogClient.Product> matches = products.stream().filter(p -> q.contains(p.name().toLowerCase(Locale.ROOT)) || q.contains(p.category().toLowerCase(Locale.ROOT)) || java.util.Arrays.stream(p.name().toLowerCase(Locale.ROOT).split("\\s+")).anyMatch(w -> w.length()> 2 && q.contains(w))).toList();
        if (matches.isEmpty()) return DONT_KNOW;
        StringBuilder sb = new StringBuilder("From the catalog:\n");
        matches.stream().limit(10).forEach(p -> sb.append("- ").append(p.name()).append(" (").append(p.category()).append(") — ").append(p.price()).append(": ").append(p.description()).append("\n"));
        return sb.toString().trim();
    }
}
