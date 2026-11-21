package com.moit.server.friendgroup;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.follow.FollowRepository;
import com.moit.server.follow.FollowService;
import com.moit.server.user.User;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 자주 쓰는 친구 묶음 ("대학 동기"). 묻기 화면의 [일부 친구]에서 한 번에 고르는 용도 */
@Service
@RequiredArgsConstructor
public class FriendGroupService {

    static final int MAX_GROUPS = 20;

    private final NamedParameterJdbcTemplate jdbc;
    private final FollowRepository followRepository;
    private final FollowService followService;

    @Transactional(readOnly = true)
    public FriendGroupsResponse list(Long me) {
        Map<Long, User> friends = followRepository.findFriends(me).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Long, FriendGroupsResponse.Group> groups = new LinkedHashMap<>();
        jdbc.query("SELECT id, name FROM friend_groups WHERE owner_id = :me ORDER BY created_at, id",
                Map.of("me", me),
                rs -> {
                    long id = rs.getLong("id");
                    groups.put(id, new FriendGroupsResponse.Group(id, rs.getString("name"), new ArrayList<>()));
                });
        if (!groups.isEmpty()) {
            jdbc.query("SELECT group_id, user_id FROM friend_group_members WHERE group_id IN (:ids) ORDER BY user_id",
                    Map.of("ids", groups.keySet()),
                    rs -> {
                        User u = friends.get(rs.getLong("user_id"));
                        if (u != null) groups.get(rs.getLong("group_id")).members().add(UserResponse.from(u));
                    });
        }
        return new FriendGroupsResponse(List.copyOf(groups.values()));
    }

    @Transactional
    public FriendGroupsResponse create(Long me, FriendGroupRequest req) {
        List<Long> members = checkedMembers(me, req);
        Integer count = jdbc.queryForObject("SELECT count(*) FROM friend_groups WHERE owner_id = :me", Map.of("me", me), Integer.class);
        if (count != null && count >= MAX_GROUPS) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "묶음은 " + MAX_GROUPS + "개까지 만들 수 있어요");
        }
        Long id = jdbc.queryForObject("INSERT INTO friend_groups (owner_id, name) VALUES (:me, :name) RETURNING id",
                new MapSqlParameterSource().addValue("me", me).addValue("name", req.name().trim()), Long.class);
        insertMembers(id, members);
        return list(me);
    }

    @Transactional
    public FriendGroupsResponse update(Long me, Long groupId, FriendGroupRequest req) {
        List<Long> members = checkedMembers(me, req);
        int updated = jdbc.update("UPDATE friend_groups SET name = :name WHERE id = :id AND owner_id = :me",
                new MapSqlParameterSource().addValue("name", req.name().trim()).addValue("id", groupId).addValue("me", me));
        if (updated == 0) throw new BusinessException(ErrorCode.NOT_FOUND, "묶음을 찾을 수 없어요");
        jdbc.update("DELETE FROM friend_group_members WHERE group_id = :id", Map.of("id", groupId));
        insertMembers(groupId, members);
        return list(me);
    }

    @Transactional
    public FriendGroupsResponse delete(Long me, Long groupId) {
        int deleted = jdbc.update("DELETE FROM friend_groups WHERE id = :id AND owner_id = :me", Map.of("id", groupId, "me", me));
        if (deleted == 0) throw new BusinessException(ErrorCode.NOT_FOUND, "묶음을 찾을 수 없어요");
        return list(me);
    }

    private List<Long> checkedMembers(Long me, FriendGroupRequest req) {
        List<Long> ids = req.memberIds().stream().distinct().toList();
        if (ids.contains(me) || !followService.areAllFriends(me, ids)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "친구만 묶음에 넣을 수 있어요");
        }
        return ids;
    }

    private void insertMembers(Long groupId, List<Long> members) {
        MapSqlParameterSource[] batch = members.stream()
                .map(u -> new MapSqlParameterSource().addValue("g", groupId).addValue("u", u))
                .toArray(MapSqlParameterSource[]::new);
        jdbc.batchUpdate("INSERT INTO friend_group_members (group_id, user_id) VALUES (:g, :u)", batch);
    }
}
