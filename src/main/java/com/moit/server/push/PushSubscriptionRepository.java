package com.moit.server.push;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class PushSubscriptionRepository {

    public record Row(String endpoint, String p256dh, String auth) {
    }

    private final NamedParameterJdbcTemplate jdbc;

    /** 같은 기기(endpoint)로 다른 계정이 로그인하면 그 계정으로 옮긴다 */
    public void upsert(Long userId, String endpoint, String p256dh, String auth) {
        jdbc.update("""
                INSERT INTO push_subscriptions (user_id, endpoint, p256dh, auth) VALUES (:u, :e, :p, :a)
                ON CONFLICT (endpoint) DO UPDATE SET user_id = :u, p256dh = :p, auth = :a
                """, new MapSqlParameterSource().addValue("u", userId).addValue("e", endpoint)
                .addValue("p", p256dh).addValue("a", auth));
    }

    public void delete(Long userId, String endpoint) {
        jdbc.update("DELETE FROM push_subscriptions WHERE user_id = :u AND endpoint = :e", Map.of("u", userId, "e", endpoint));
    }

    public void deleteByEndpoint(String endpoint) {
        jdbc.update("DELETE FROM push_subscriptions WHERE endpoint = :e", Map.of("e", endpoint));
    }

    public List<Row> findByUserIds(Collection<Long> userIds) {
        if (userIds.isEmpty()) return List.of();
        return jdbc.query("SELECT endpoint, p256dh, auth FROM push_subscriptions WHERE user_id IN (:ids)",
                Map.of("ids", userIds), (rs, i) -> new Row(rs.getString("endpoint"), rs.getString("p256dh"), rs.getString("auth")));
    }
}
