package com.moit.server.follow.dto;

import java.util.List;

/** 내가 팔로우한 사람 (최근 순). pendingCount: 아직 나를 맞팔하지 않은 사람 수 */
public record FollowingResponse(List<FollowUserResponse> following, long pendingCount) {
}
