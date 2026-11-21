package com.moit.server.user.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class NotificationSettingsRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public Optional<NotificationSettings> find(Long userId) {
        return jdbc.query("SELECT notify_follow, notify_buried, notify_opened FROM users WHERE id = :u",
                Map.of("u", userId),
                (rs, i) -> new NotificationSettings(rs.getBoolean(1), rs.getBoolean(2), rs.getBoolean(3))).stream().findFirst();
    }

    /** null인 칸은 그대로 둔다 */
    public void update(Long userId, NotificationSettings s) {
        jdbc.update("""
                UPDATE users SET notify_follow = COALESCE(:f, notify_follow),
                                 notify_buried = COALESCE(:b, notify_buried),
                                 notify_opened = COALESCE(:o, notify_opened)
                WHERE id = :u
                """, new MapSqlParameterSource().addValue("u", userId)
                .addValue("f", s.follow()).addValue("b", s.buried()).addValue("o", s.opened()));
    }

    /** userIds 중에서 이 알림을 켜 둔 사람만 */
    public List<Long> filterEnabled(Collection<Long> userIds, NotificationType type) {
        if (userIds.isEmpty()) return List.of();
        return jdbc.queryForList("SELECT id FROM users WHERE id IN (:ids) AND " + type.column(),
                Map.of("ids", userIds), Long.class);
    }
}
