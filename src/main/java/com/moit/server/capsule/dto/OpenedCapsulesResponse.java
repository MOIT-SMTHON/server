package com.moit.server.capsule.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moit.server.user.dto.UserResponse;

import java.time.Instant;
import java.util.List;

/** 내가 연 추억 목록 (내 정보 화면). 최근에 연 순. */
public record OpenedCapsulesResponse(List<Item> capsules) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            Long id,
            String placeName,
            double lat,
            double lng,
            Instant createdAt,
            Instant openedAt,
            UserResponse owner,
            String bodyPreview,
            int photoCount,
            int videoCount,
            int audioCount,
            String thumbnailUrl
    ) {
    }
}
