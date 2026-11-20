package com.moit.server.capsule.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moit.server.capsule.Stage;
import com.moit.server.lock.dto.LockQuestionResponse;
import com.moit.server.user.dto.UserResponse;

import java.time.Instant;
import java.util.List;

/**
 * 화면용 주변 캡슐. FOG에는 정확한 좌표·묻은 사람을 절대 넣지 않는다.
 * nearestDistance: 아직 열지 않은 친구 캡슐 중 가장 가까운 거리 (없으면 null)
 */
public record NearbyResponse(List<Item> capsules, Integer nearestDistance) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Item(
            Long id,
            Stage stage,
            int distance,
            Fog fog,
            Double lat,
            Double lng,
            String placeName,
            UserResponse owner,
            Instant createdAt,
            LockInfo lock,
            Instant openAt
    ) {
        public static Item fog(Long id, int distance, Fog fog) {
            return new Item(id, Stage.FOG, distance, fog, null, null, null, null, null, null, null);
        }

        public static Item revealed(Long id, Stage stage, int distance, double lat, double lng, String placeName,
                                    UserResponse owner, Instant createdAt, LockInfo lock, Instant openAt) {
            return new Item(id, stage, distance, null, lat, lng, placeName, owner, createdAt, lock, openAt);
        }
    }

    public record Fog(double lat, double lng, int radius) {
    }

    /** OPENABLE일 때만: 잠금 방식 (질문이면 질문과 답 형식) */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LockInfo(String type, LockQuestionResponse question) {
    }
}
