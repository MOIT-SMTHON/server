package com.moit.server.profile;

import com.moit.server.user.dto.UserResponse;

import java.util.List;

/** 나와 그 사람 모두와 친구인 사람 (닉네임 순) */
public record MutualFriendsResponse(List<UserResponse> friends) {
}
