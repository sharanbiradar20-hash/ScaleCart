package com.scalecart.ai;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
/** No real LLM key anywhere: the ChatClient is mocked. */

class AssistantServiceTest {
    static final List<CatalogClient.Product> CATALOG = List.of(new CatalogClient.Product(1, "Widget Pro", "A sturdy widget", new BigDecimal("19.99"), "widgets"), new CatalogClient.Product(2, "Gadget Mini", "A small gadget", new BigDecimal("9.99"), "gadgets"));
    @SuppressWarnings("unchecked") ObjectProvider<ChatClient> provider(ChatClient c) {
        ObjectProvider<ChatClient> p = mock(ObjectProvider.class);
        when(p.getIfAvailable()).thenReturn(c);
        return p;
    }
    @Test void unknownQuestionSaysDontKnow() {
        var svc = new AssistantService(() -> CATALOG, provider(null), false);
        var a = svc.ask("What is the capital of France?");
        assertTrue(a.answer().contains("don't know"), a.answer());
        assertEquals("catalog", a.source());
    }
    @Test void catalogQuestionAnsweredFromCatalogWithoutLlm() {
        var svc = new AssistantService(() -> CATALOG, provider(null), false);
        var a = svc.ask("How much is the Widget Pro?");
        assertTrue(a.answer().contains("Widget Pro") && a.answer().contains("19.99"), a.answer());
    }
    @Test void llmErrorFallsBackToCatalog() {
        ChatClient client = mock(ChatClient.class);
        var spec = mock(ChatClient.ChatClientRequestSpec.class, RETURNS_DEEP_STUBS);
        when(client.prompt()).thenReturn(spec);
        when(spec.system(anyString()).user(anyString()).call().content()).thenThrow(new RuntimeException("LLM unavailable"));
        var svc = new AssistantService(() -> CATALOG, provider(client), true);
        var a = svc.ask("Tell me about gadgets");
        assertTrue(a.answer().contains("Gadget Mini"), a.answer());
        assertEquals("catalog", a.source());
    }
    @Test void catalogOutageSaysDontKnow() {
        var svc = new AssistantService(() -> {throw new RuntimeException("product-service down");}, provider(null), false);
        assertTrue(svc.ask("widgets?").answer().contains("don't know"));
    }
    @Test void stopWordsAndNullDescriptionDoNotCauseBadMatches() {
        var catalog = List.of(
            new CatalogClient.Product(1, "Widget Pro", null, new BigDecimal("19.99"), "widgets")
        );
        var svc = new AssistantService(() -> catalog, provider(null), false);
        assertTrue(svc.ask("Is there a pro plan available?").answer().contains("don't know"));
        var answer = svc.ask("Tell me about widget");
        assertTrue(answer.answer().contains("Widget Pro"));
        assertFalse(answer.answer().contains("null"));
    }
}
