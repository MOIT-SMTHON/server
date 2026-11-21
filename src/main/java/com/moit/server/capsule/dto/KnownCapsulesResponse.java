package com.moit.server.capsule.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moit.server.capsule.Stage;
import com.moit.server.user.dto.UserResponse;

import java.time.Instant;
import java.util.List;

/**
 * 지도용 "내가 아는 추억": 내가 묻은 것(MINE) + 내가 연 것(OPENED), 거리와 상관없이 전부.
 * 발견 중인 캡슐(FOG/REVEALED/OPENABLE)은 nearby에서 온다. 프론트는 id로 합친다.
 */
public record KnownCapsulesResponse(List<Item> capsules) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            Long id,
            Stage stage,
            double lat,
            double lng,
            String placeName,
            UserResponse owner,
            Instant createdAt,
            Instant openedAt,
            /** MINE일 때만: 시간 잠금 시각 (없으면 빠짐) */
            Instant openAt
    ) {
    }
}
