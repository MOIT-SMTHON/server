package com.moit.server.capsule;

import java.util.Optional;

/**
 * 거리 단계 판정 (서버가 기준).
 * 제외 > 400m / FOG 200~400m / REVEALED 100~200m / OPENABLE ≤ 100m(+GPS 여유) / OPENED·MINE은 400m 안에서 우선.
 */
public final class StageResolver {

    public static final double DISCOVER_RADIUS_M = 400;
    public static final double REVEAL_RADIUS_M = 200;
    public static final double OPEN_RADIUS_M = 100;
    public static final double MAX_ACCURACY_BONUS_M = 30;
    public static final double FOG_RADIUS_M = 200;

    private StageResolver() {
    }

    public static Optional<Stage> resolve(boolean mine, boolean opened, double distance, Double accuracy) {
        if (distance > DISCOVER_RADIUS_M) return Optional.empty();
        if (mine) return Optional.of(Stage.MINE);
        if (opened) return Optional.of(Stage.OPENED);
        if (distance <= openRadius(accuracy)) return Optional.of(Stage.OPENABLE);
        if (distance <= REVEAL_RADIUS_M) return Optional.of(Stage.REVEALED);
        return Optional.of(Stage.FOG);
    }

    /** 열기 판정 거리: 100m + min(accuracy, 30m). nearby의 OPENABLE과 open API가 같은 기준을 쓴다. */
    public static double openRadius(Double accuracy) {
        double bonus = accuracy == null || accuracy.isNaN() || accuracy < 0 ? 0 : Math.min(accuracy, MAX_ACCURACY_BONUS_M);
        return OPEN_RADIUS_M + bonus;
    }
}
