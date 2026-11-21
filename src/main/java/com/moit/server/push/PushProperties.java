package com.moit.server.push;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** 웹 푸시 VAPID 키. 비어 있으면 푸시 기능이 꺼진다 (나머지 기능은 그대로). */
@ConfigurationProperties(prefix = "app.push")
public record PushProperties(String vapidPublicKey, String vapidPrivateKey, String subject) {

    public boolean configured() {
        return vapidPublicKey != null && !vapidPublicKey.isBlank() && vapidPrivateKey != null && !vapidPrivateKey.isBlank();
    }
}
