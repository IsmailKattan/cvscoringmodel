package com.cvscoring.cvscoringsystem.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;


/**
 * Configuration class for Ollama API integration.
 */
@Configuration
public class OllamaConfig {

    /**
     * The base URL for the Ollama API, injected from application properties.
     */
    @Value("${ollama.url}")
    private String ollamaUrl;

    /**
     * Creates and configures a RestClient bean for interacting with the Ollama API.
     *
     * @return a configured RestClient instance
     */
    @Bean
    public RestClient ollamaRestClient() {
        return RestClient.builder()
                .baseUrl(ollamaUrl)
                .defaultHeader("Content-Type", "application/json")
                .build();
    }

    /**
     * Creates and configures an ObjectMapper bean for JSON serialization and deserialization.
     *
     * @return a configured ObjectMapper instance
     */
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}