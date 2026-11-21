package com.moit.server.user.dto;

import com.moit.server.user.ProfileImages;
import com.moit.server.user.User;

/** 다른 응답에 끼워 쓰는 사용자 요약. profileImageUrl은 1시간짜리 서명 URL (사진이 없으면 null). */
public record UserResponse(Long id, String loginId, String nickname, String profileImageUrl) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getLoginId(), user.getNickname(), ProfileImages.urlOf(user));
    }
}
