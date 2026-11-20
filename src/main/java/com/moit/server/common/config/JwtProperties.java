package com.moit.server.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, Duration expiration) {

    public JwtProperties {
        if (secret == null || secret.isBlank() || secret.length() < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET 환경 변수가 없거나 32자보다 짧습니다. `openssl rand -base64 48`로 만들어 .env 또는 배포 환경 변수에 넣으세요.");
        }
        if (expiration == null) {
            expiration = Duration.ofDays(30);
        }
    }
}
