package com.scalecart.ai;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
/** ChatClient exists only when explicitly enabled (scalecart.ai.enabled=true) with a real SPRING_AI_OPENAI_API_KEY. */

@Configuration
public class AiConfig {
    @Bean @ConditionalOnProperty(name = "scalecart.ai.enabled", havingValue = "true") ChatClient chatClient(ChatClient.Builder builder) {
        return builder.build();
    }
}
