package com.moit.server.follow;

import java.io.Serializable;

public record FollowId(Long followerId, Long followingId) implements Serializable {
    public FollowId() {
        this(null, null);
    }
}
