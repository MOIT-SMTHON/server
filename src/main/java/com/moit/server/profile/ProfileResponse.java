package com.moit.server.profile;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.moit.server.user.dto.UserResponse;

import java.util.List;

/**
 * 다른 사람(또는 나)의 프로필.
 * unfoundCount: 친구일 때만, 그 사람이 나에게 공개한 추억 중 내가 아직 열지 않은 수. 친구가 아니거나 나면 null.
 * 위치를 짐작할 수 있는 정보(좌표·장소명·날짜)는 넣지 않는다.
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
        long buriedCount,
        long followerCount,
        long followingCount,
        long mutualFriendCount,
        List<UserResponse> mutualFriendsPreview,
        Long unfoundCount
) {
}
