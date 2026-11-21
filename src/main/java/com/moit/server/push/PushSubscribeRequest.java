package com.moit.server.push;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 브라우저 PushSubscription.toJSON() 모양 그대로: { endpoint, keys: { p256dh, auth } } */
public record PushSubscribeRequest(
        @NotBlank @Size(max = 1000) String endpoint,
        @NotNull @Valid Keys keys
) {
    public record Keys(@NotBlank @Size(max = 200) String p256dh, @NotBlank @Size(max = 100) String auth) {
    }
}
