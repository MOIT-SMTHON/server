package com.moit.server.auth.dto;

import com.moit.server.user.dto.UserResponse;

public record TokenResponse(String accessToken, UserResponse user) {
}
