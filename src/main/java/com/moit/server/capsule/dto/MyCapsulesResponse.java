package com.moit.server.capsule.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moit.server.capsule.LockType;
import com.moit.server.capsule.Visibility;

import java.time.Instant;
import java.util.List;

public record MyCapsulesResponse(List<Item> capsules) {

    /** thumbnailUrl: 첫 사진의 1시간짜리 서명 URL (사진이 없으면 null) */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            Long id,
            String placeName,
            double lat,
            double lng,
            Instant createdAt,
            Visibility visibility,
            LockType lockType,
            String bodyPreview,
            int photoCount,
            int videoCount,
            int audioCount,
            String thumbnailUrl,
            long openedCount,
            /** 시간 잠금: 이 시각부터 친구에게 보인다 (없으면 빠짐) */
            Instant openAt
    ) {
    }
}
