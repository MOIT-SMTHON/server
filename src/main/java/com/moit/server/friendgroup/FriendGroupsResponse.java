package com.moit.server.friendgroup;

import com.moit.server.user.dto.UserResponse;

import java.util.List;

/** members에는 지금도 친구인 사람만 들어간다 (친구가 끊긴 사람은 빠짐) */
public record FriendGroupsResponse(List<Group> groups) {

    public record Group(Long id, String name, List<UserResponse> members) {
    }
}
