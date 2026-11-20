package com.moit.server.capsule;

import java.io.Serializable;

public record CapsuleViewerId(Long capsuleId, Long userId) implements Serializable {
    public CapsuleViewerId() {
        this(null, null);
    }
}
