package com.moit.server.follow;

import com.moit.server.follow.dto.FollowUserResponse;
import com.moit.server.user.ProfileImages;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

/** 팔로워·팔로잉 목록과 "새 팔로워" 확인 시각 (사람마다 맞팔 여부까지 한 번의 쿼리로) */
@Repository
@RequiredArgsConstructor
public class FollowListRepository {

    /** 해커톤 규모에서는 넉넉한 상한. 넘으면 최근 것만 */
    static final int LIMIT = 500;

    private final NamedParameterJdbcTemplate jdbc;

    /** 나를 팔로우한 사람 */
    public List<FollowUserResponse> followers(Long me) {
        return jdbc.query("""
                SELECT u.id, u.login_id, u.nickname, u.profile_image_key, f.created_at AS followed_at,
                       EXISTS (SELECT 1 FROM follows r WHERE r.follower_id = :me AND r.following_id = u.id) AS i_follow,
                       TRUE AS follows_me,
                       f.created_at > COALESCE((SELECT followers_seen_at FROM users WHERE id = :me), '-infinity') AS is_new
                FROM follows f JOIN users u ON u.id = f.follower_id
                WHERE f.following_id = :me
                ORDER BY f.created_at DESC, u.id DESC
                LIMIT :limit
                """, Map.of("me", me, "limit", LIMIT), ROW);
    }

    /** 내가 팔로우한 사람 */
    public List<FollowUserResponse> following(Long me) {
        return jdbc.query("""
                SELECT u.id, u.login_id, u.nickname, u.profile_image_key, f.created_at AS followed_at,
                       TRUE AS i_follow,
                       EXISTS (SELECT 1 FROM follows r WHERE r.follower_id = u.id AND r.following_id = :me) AS follows_me,
                       FALSE AS is_new
                FROM follows f JOIN users u ON u.id = f.following_id
                WHERE f.follower_id = :me
                ORDER BY f.created_at DESC, u.id DESC
                LIMIT :limit
                """, Map.of("me", me, "limit", LIMIT), ROW);
    }

    public long countNewFollowers(Long me) {
        Long n = jdbc.queryForObject("""
                SELECT count(*) FROM follows f
                WHERE f.following_id = :me
                  AND f.created_at > COALESCE((SELECT followers_seen_at FROM users WHERE id = :me), '-infinity')
                """, Map.of("me", me), Long.class);
        return n == null ? 0 : n;
    }

    public long countFollowers(Long me) {
        Long n = jdbc.queryForObject("SELECT count(*) FROM follows WHERE following_id = :me", Map.of("me", me), Long.class);
        return n == null ? 0 : n;
    }

    public long countFollowing(Long me) {
        Long n = jdbc.queryForObject("SELECT count(*) FROM follows WHERE follower_id = :me", Map.of("me", me), Long.class);
        return n == null ? 0 : n;
    }

    /** 팔로워 목록을 확인했다 → 지금까지의 팔로워는 더 이상 "새 팔로워"가 아님 */
    public void markFollowersSeen(Long me) {
        jdbc.update("UPDATE users SET followers_seen_at = now() WHERE id = :me", Map.of("me", me));
    }

    private static final RowMapper<FollowUserResponse> ROW = (rs, i) -> {
        boolean iFollow = rs.getBoolean("i_follow");
        boolean followsMe = rs.getBoolean("follows_me");
        return new FollowUserResponse(
                rs.getLong("id"), rs.getString("login_id"), rs.getString("nickname"),
                ProfileImages.urlOfKey(rs.getString("profile_image_key")),
                iFollow, followsMe, iFollow && followsMe,
                rs.getTimestamp("followed_at").toInstant(),
                rs.getBoolean("is_new"));
    };
}
