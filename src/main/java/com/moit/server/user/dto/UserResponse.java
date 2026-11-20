package com.moit.server.user.dto;

import com.moit.server.user.User;

/** 다른 응답에 끼워 쓰는 사용자 요약. profileImageUrl은 프로필 사진 기능 전까지 null. */
public record UserResponse(Long id, String loginId, String nickname, String profileImageUrl) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getLoginId(), user.getNickname(), null);
    }
}
