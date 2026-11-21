package com.moit.server.capsule;

import java.time.Instant;

/** 반경 검색 결과 한 줄 (거리 포함) */
public record CapsuleRow(
        Long id,
        Long ownerId,
        double lat,
        double lng,
        double fogLat,
        double fogLng,
        String placeName,
        LockType lockType,
        Short questionId,
        String customQuestion,
        Instant openAt,
        Instant createdAt,
        boolean opened,
        double distance
) {
}
