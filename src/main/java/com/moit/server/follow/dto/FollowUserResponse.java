package com.moit.server.follow.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;

/**
 * 팔로워/팔로잉 목록의 한 사람.
 *  - 팔로워 목록: iFollow=false면 "맞팔로우" 버튼, isNew=true면 마지막 확인 뒤에 새로 팔로우한 사람
 *  - 팔로잉 목록: followsMe=false면 상대가 아직 맞팔하지 않은 "대기" 상태 → "취소" 버튼
 * followedAt: 그 팔로우가 걸린 시각 (팔로워 목록은 상대가 나를, 팔로잉 목록은 내가 상대를)
 */
public record FollowUserResponse(
        Long id,
        String loginId,
        String nickname,
        String profileImageUrl,
        @JsonProperty("iFollow") boolean iFollow,
        @JsonProperty("followsMe") boolean followsMe,
        @JsonProperty("friend") boolean friend,
        Instant followedAt,
        @JsonProperty("isNew") boolean isNew
) {
}
