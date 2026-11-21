package com.moit.server.follow.dto;

import java.util.List;

/** 나를 팔로우한 사람 (최근 순). newCount: 마지막 확인 뒤에 새로 팔로우한 사람 수 */
public record FollowersResponse(List<FollowUserResponse> followers, long newCount) {
}
