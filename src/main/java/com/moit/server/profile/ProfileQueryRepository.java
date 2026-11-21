package com.moit.server.profile;

import com.moit.server.user.ProfileImages;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class ProfileQueryRepository {

    /** u가 나(:me)와도, 그 사람(:t)과도 서로 팔로우 */
    private static final String MUTUAL = """
            FROM users u
            WHERE EXISTS (SELECT 1 FROM follows a WHERE a.follower_id = :me AND a.following_id = u.id)
              AND EXISTS (SELECT 1 FROM follows b WHERE b.follower_id = u.id AND b.following_id = :me)
              AND EXISTS (SELECT 1 FROM follows c WHERE c.follower_id = :t AND c.following_id = u.id)
              AND EXISTS (SELECT 1 FROM follows d WHERE d.follower_id = u.id AND d.following_id = :t)
            """;

    private static final RowMapper<UserResponse> USER = (rs, i) -> new UserResponse(
            rs.getLong("id"), rs.getString("login_id"), rs.getString("nickname"),
            ProfileImages.urlOfKey(rs.getString("profile_image_key")));

    private final NamedParameterJdbcTemplate jdbc;

    public long countMutualFriends(Long me, Long target) {
        Long n = jdbc.queryForObject("SELECT count(*) " + MUTUAL, Map.of("me", me, "t", target), Long.class);
        return n == null ? 0 : n;
    }

    /** limit이 null이면 전체 */
    public List<UserResponse> mutualFriends(Long me, Long target, Integer limit) {
        String sql = "SELECT u.id, u.login_id, u.nickname, u.profile_image_key " + MUTUAL
                + " ORDER BY u.nickname, u.id" + (limit == null ? "" : " LIMIT " + limit);
        return jdbc.query(sql, Map.of("me", me, "t", target), USER);
    }

    /**
     * 그 사람이 묻은 추억 중 나에게 공개된 것(FRIENDS, 또는 SELECTED에 내가 포함)이면서 내가 아직 안 연 것.
     * PRIVATE는 빼고, 시간 잠금(open_at)이 안 풀린 것은 센다. 친구인지는 부르는 쪽에서 확인한다.
     */
    public long countUnfound(Long me, Long owner) {
        Long n = jdbc.queryForObject("""
                SELECT count(*) FROM capsules c
                WHERE c.owner_id = :owner
                  AND (c.visibility = 'FRIENDS'
                       OR (c.visibility = 'SELECTED'
                           AND EXISTS (SELECT 1 FROM capsule_viewers v WHERE v.capsule_id = c.id AND v.user_id = :me)))
                  AND NOT EXISTS (SELECT 1 FROM capsule_opens o WHERE o.capsule_id = c.id AND o.user_id = :me)
                """, Map.of("me", me, "owner", owner), Long.class);
        return n == null ? 0 : n;
    }
}
