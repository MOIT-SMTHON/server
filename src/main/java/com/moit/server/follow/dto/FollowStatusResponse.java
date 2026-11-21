package com.moit.server.follow.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.moit.server.user.User;

/** 사용자 검색·팔로우 응답. 서로 팔로우하면 friend = true. */
public record FollowStatusResponse(
        Long id,
        String loginId,
        String nickname,
        String profileImageUrl,
        @JsonProperty("iFollow") boolean iFollow,
        @JsonProperty("followsMe") boolean followsMe,
        @JsonProperty("friend") boolean friend
) {
    public static FollowStatusResponse of(User user, boolean iFollow, boolean followsMe) {
        return new FollowStatusResponse(user.getId(), user.getLoginId(), user.getNickname(), com.moit.server.user.ProfileImages.urlOf(user),
                iFollow, followsMe, iFollow && followsMe);
    }
}
