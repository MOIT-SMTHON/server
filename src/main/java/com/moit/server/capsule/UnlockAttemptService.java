package com.moit.server.capsule;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.function.BooleanSupplier;

/**
 * 잠금 풀기 시도. (캡슐, 사용자) 행을 FOR UPDATE로 잠가 같은 사람이 동시에 여러 번 넣어보는 것을 한 줄로 세운다.
 * 예외 대신 결과를 돌려줘서, 틀린 횟수 기록이 롤백되지 않게 한다.
 */
@Service
@RequiredArgsConstructor
public class UnlockAttemptService {

    public static final int MAX_FAILS = 5;
    public static final Duration LOCKOUT = Duration.ofMinutes(30);

    private final NamedParameterJdbcTemplate jdbc;

    public sealed interface Result {
        record Success() implements Result {
        }

        record Wrong(int remainingAttempts) implements Result {
        }

        record LockedOut(long retryAfterSec) implements Result {
        }
    }

    @Transactional
    public Result attempt(Long capsuleId, Long userId, BooleanSupplier answerMatches) {
        var p = new MapSqlParameterSource().addValue("c", capsuleId).addValue("u", userId);
        jdbc.update("INSERT INTO unlock_attempts (capsule_id, user_id) VALUES (:c, :u) ON CONFLICT DO NOTHING", p);
        var row = jdbc.queryForMap(
                "SELECT fail_count, locked_until FROM unlock_attempts WHERE capsule_id = :c AND user_id = :u FOR UPDATE", p);

        Instant now = Instant.now();
        Timestamp lockedUntil = (Timestamp) row.get("locked_until");
        if (lockedUntil != null && lockedUntil.toInstant().isAfter(now)) {
            return new Result.LockedOut(secondsUntil(now, lockedUntil.toInstant()));
        }

        if (answerMatches.getAsBoolean()) {
            jdbc.update("UPDATE unlock_attempts SET fail_count = 0, locked_until = NULL WHERE capsule_id = :c AND user_id = :u", p);
            jdbc.update("INSERT INTO capsule_opens (capsule_id, user_id) VALUES (:c, :u) ON CONFLICT DO NOTHING", p);
            return new Result.Success();
        }

        int fails = ((Number) row.get("fail_count")).intValue() + 1;
        if (fails >= MAX_FAILS) {
            Instant until = now.plus(LOCKOUT);
            jdbc.update("UPDATE unlock_attempts SET fail_count = 0, locked_until = :until WHERE capsule_id = :c AND user_id = :u",
                    p.addValue("until", Timestamp.from(until)));
            return new Result.LockedOut(LOCKOUT.toSeconds());
        }
        jdbc.update("UPDATE unlock_attempts SET fail_count = :f, locked_until = NULL WHERE capsule_id = :c AND user_id = :u",
                p.addValue("f", fails));
        return new Result.Wrong(MAX_FAILS - fails);
    }

    private static long secondsUntil(Instant now, Instant until) {
        return Math.max(1, (long) Math.ceil(Duration.between(now, until).toMillis() / 1000.0));
    }
}
