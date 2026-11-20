package com.moit.server.capsule;

import java.io.Serializable;

public record CapsuleOpenId(Long capsuleId, Long userId) implements Serializable {
    public CapsuleOpenId() {
        this(null, null);
    }
}
