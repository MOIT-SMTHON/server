package com.moit.server.user.dto;

/**
 * 내 정보 + 통계: 묻은 수 / 연 수 / 내 캡슐을 연 친구 수 /
 * 팔로워 수 / 팔로잉 수 / 새 팔로워 수 (팔로워 목록을 마지막으로 확인한 뒤 나를 팔로우한 사람)
 */
public record MeResponse(Long id, String loginId, String nickname, String profileImageUrl, String bio, Stats stats) {

    public record Stats(long buriedCount, long openedCount, long openedByFriendsCount,
                        long followerCount, long followingCount, long newFollowerCount) {
    }
}
