package com.moit.server.follow;

/** 새로 팔로우했다 (커밋 후 웹 푸시로 상대에게 알림). mutual: 이 팔로우로 서로 팔로우(친구)가 됨 */
public record UserFollowedEvent(Long followerId, Long targetId, boolean mutual) {
}
