package com.moit.server.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/** CORS_ALLOWED_ORIGINS는 콤마로 구분 (예: https://a.vercel.app,http://localhost:5173) */
@ConfigurationProperties(prefix = "app.cors")
public record CorsProperties(List<String> allowedOrigins) {

    public CorsProperties {
        allowedOrigins = allowedOrigins == null ? List.of() : allowedOrigins.stream()
                .map(String::trim)
                .map(o -> o.endsWith("/") ? o.substring(0, o.length() - 1) : o)
                .filter(o -> !o.isEmpty())
                .toList();
    }
}
