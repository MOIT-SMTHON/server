package com.moit.server.follow.dto;

import com.moit.server.user.dto.UserResponse;

import java.util.List;

public record FriendsResponse(List<UserResponse> friends) {
}
