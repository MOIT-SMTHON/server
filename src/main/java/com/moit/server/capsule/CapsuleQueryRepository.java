package com.moit.server.capsule;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * 반경 검색 (기획서 8장): 범위 사각형으로 인덱스(lat, lng)를 타고, 하버사인으로 정확한 거리를 계산한다.
 * 공개 범위: 내 캡슐 / 친구(서로 팔로우)의 FRIENDS 캡슐 / capsule_viewers에 내가 있는 SELECTED 캡슐.
 */
@Repository
@RequiredArgsConstructor
public class CapsuleQueryRepository {

    private static final double METERS_PER_DEG_LAT = 111_320d;

    /**
     * 내가 볼 수 있는 캡슐 조건 (c = capsules, :me = 내 id).
     * 한 번 연 캡슐은 받은 편지처럼 내 것: 나중에 친구가 끊겨도 계속 볼 수 있다.
     */
    static final String VISIBLE_TO_ME = """
            (c.owner_id = :me
             OR EXISTS (SELECT 1 FROM capsule_opens mo WHERE mo.capsule_id = c.id AND mo.user_id = :me)
             OR (c.visibility = 'FRIENDS'
                 AND EXISTS (SELECT 1 FROM follows f1 WHERE f1.follower_id = :me AND f1.following_id = c.owner_id)
                 AND EXISTS (SELECT 1 FROM follows f2 WHERE f2.follower_id = c.owner_id AND f2.following_id = :me))
             OR (c.visibility = 'SELECTED'
                 AND EXISTS (SELECT 1 FROM capsule_viewers v WHERE v.capsule_id = c.id AND v.user_id = :me)))
            """;

    private static final String DISTANCE = """
            6371000 * 2 * ASIN(LEAST(1, SQRT(
                POWER(SIN(RADIANS(c.lat - :lat) / 2), 2) +
                COS(RADIANS(:lat)) * COS(RADIANS(c.lat)) *
                POWER(SIN(RADIANS(c.lng - :lng) / 2), 2)
            )))
            """;

    private static final String SELECT_ROWS = """
            SELECT * FROM (
              SELECT c.id, c.owner_id, c.lat, c.lng, c.fog_lat, c.fog_lng, c.place_name, c.lock_type,
                     c.question_id, c.custom_question, c.open_at, c.created_at,
                     (o.user_id IS NOT NULL) AS opened,
                     %s AS distance
              FROM capsules c
              LEFT JOIN capsule_opens o ON o.capsule_id = c.id AND o.user_id = :me
              WHERE c.lat BETWEEN :minLat AND :maxLat
                AND c.lng BETWEEN :minLng AND :maxLng
                AND %s
                %s
            ) t
            WHERE t.distance <= :radius
            ORDER BY t.distance
            LIMIT :limit
            """;

    private static final RowMapper<CapsuleRow> ROW_MAPPER = (rs, i) -> new CapsuleRow(
            rs.getLong("id"),
            rs.getLong("owner_id"),
            rs.getDouble("lat"),
            rs.getDouble("lng"),
            rs.getDouble("fog_lat"),
            rs.getDouble("fog_lng"),
            rs.getString("place_name"),
            LockType.valueOf(rs.getString("lock_type")),
            rs.getObject("question_id") == null ? null : rs.getShort("question_id"),
            rs.getString("custom_question"),
            toInstant(rs.getTimestamp("open_at")),
            toInstant(rs.getTimestamp("created_at")),
            rs.getBoolean("opened"),
            rs.getDouble("distance"));

    private final NamedParameterJdbcTemplate jdbc;

    /**
     * 시간 잠금(open_at)이 아직 안 풀린 남의 캡슐은 아예 없는 것처럼 뺀다 (발견·거리·지오펜스 모두).
     * 열리는 시각이 지나면 다음 조회부터 저절로 나타난다.
     */
    private static final String NOT_HIDDEN_BY_TIME = "AND (c.owner_id = :me OR c.open_at IS NULL OR c.open_at <= now())";

    /** 화면용: 내가 볼 수 있는 반경 안 캡슐 전부 (내 것·연 것 포함) */
    public List<CapsuleRow> findVisibleWithin(Long me, double lat, double lng, double radiusM, int limit) {
        return query(me, lat, lng, radiusM, limit, NOT_HIDDEN_BY_TIME);
    }

    /** 지오펜스용: 내가 볼 수 있고, 아직 안 열었고, 내가 묻지 않은 캡슐 */
    public List<CapsuleRow> findWatchable(Long me, double lat, double lng, double radiusM, int limit) {
        return query(me, lat, lng, radiusM, limit, "AND c.owner_id <> :me AND o.user_id IS NULL " + NOT_HIDDEN_BY_TIME);
    }

    /** 열기·다시 보기용: 내가 볼 수 있는 캡슐 한 개와 내 위치까지의 거리 */
    public Optional<CapsuleRow> findVisibleById(Long me, Long capsuleId, double lat, double lng) {
        String sql = """
                SELECT c.id, c.owner_id, c.lat, c.lng, c.fog_lat, c.fog_lng, c.place_name, c.lock_type,
                       c.question_id, c.custom_question, c.open_at, c.created_at,
                       (o.user_id IS NOT NULL) AS opened,
                       %s AS distance
                FROM capsules c
                LEFT JOIN capsule_opens o ON o.capsule_id = c.id AND o.user_id = :me
                WHERE c.id = :id AND %s
                """.formatted(DISTANCE, VISIBLE_TO_ME);
        var params = new MapSqlParameterSource().addValue("me", me).addValue("id", capsuleId)
                .addValue("lat", lat).addValue("lng", lng);
        return jdbc.query(sql, params, ROW_MAPPER).stream().findFirst();
    }

    private List<CapsuleRow> query(Long me, double lat, double lng, double radiusM, int limit, String extra) {
        // 범위 사각형: 반경보다 약간 크게 (위도에 따라 경도 1도의 거리가 달라짐)
        double box = radiusM * 1.1;
        double dLat = box / METERS_PER_DEG_LAT;
        double dLng = box / (METERS_PER_DEG_LAT * Math.max(0.01, Math.cos(Math.toRadians(lat))));
        var params = new MapSqlParameterSource()
                .addValue("me", me)
                .addValue("lat", lat).addValue("lng", lng)
                .addValue("minLat", lat - dLat).addValue("maxLat", lat + dLat)
                .addValue("minLng", lng - dLng).addValue("maxLng", lng + dLng)
                .addValue("radius", radiusM)
                .addValue("limit", limit);
        return jdbc.query(SELECT_ROWS.formatted(DISTANCE, VISIBLE_TO_ME, extra), params, ROW_MAPPER);
    }

    private static Instant toInstant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
