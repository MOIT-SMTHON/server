package com.moit.server.profile;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.moit.server.user.dto.UserResponse;

import java.util.List;

/**
 * 다른 사람(또는 나)의 프로필.
 * 추억이 있다는 사실은 근처에서 갑자기 발견돼야 하므로, 다른 사람의 추억 개수는 주지 않는다.
 * buriedCount: 내 프로필일 때만 숫자, 다른 사람이면 null.
 */
public record ProfileResponse(
        Long id,
        String loginId,
        String nickname,
        String profileImageUrl,
        String bio,
        @JsonProperty("iFollow") boolean iFollow,
        @JsonProperty("followsMe") boolean followsMe,
        @JsonProperty("friend") boolean friend,
        Long buriedCount,
        long followerCount,
        long followingCount,
        long mutualFriendCount,
        List<UserResponse> mutualFriendsPreview
) {
}
