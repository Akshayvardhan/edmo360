package com.edmo360.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("edmo.llm")
public record LlmProperties(String apiKey, String baseUrl, String model) {

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
