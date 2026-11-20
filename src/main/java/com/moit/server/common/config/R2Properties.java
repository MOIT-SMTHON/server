package com.moit.server.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "app.r2")
public record R2Properties(
        String accountId,
        String accessKeyId,
        String secretAccessKey,
        String bucket,
        Duration uploadExpiration,
        Duration downloadExpiration
) {
    public R2Properties {
        if (uploadExpiration == null) uploadExpiration = Duration.ofMinutes(10);
        if (downloadExpiration == null) downloadExpiration = Duration.ofHours(1);
    }

    public boolean configured() {
        return notBlank(accountId) && notBlank(accessKeyId) && notBlank(secretAccessKey) && notBlank(bucket);
    }

    public String endpoint() {
        return "https://" + accountId + ".r2.cloudflarestorage.com";
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }
}
