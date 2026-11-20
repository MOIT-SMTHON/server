package com.moit.server.user.dto;

/** 내 정보 + 통계 (묻은 수 / 연 수 / 내 캡슐을 연 친구 수) */
public record MeResponse(Long id, String loginId, String nickname, String profileImageUrl, Stats stats) {

    public record Stats(long buriedCount, long openedCount, long openedByFriendsCount) {
    }
}
