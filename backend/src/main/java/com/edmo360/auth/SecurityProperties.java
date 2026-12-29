package com.edmo360.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

@ConfigurationProperties("edmo.security")
public record SecurityProperties(String jwtSecret, Duration tokenLifetime, List<String> allowedOrigins) {
}
