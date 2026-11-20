package com.moit.server.common.geo;

import java.security.SecureRandom;

/** 거리 계산과 좌표 이동 (단위: m, 도) */
public final class GeoUtils {

    public static final double EARTH_RADIUS_M = 6_371_000d;
    private static final SecureRandom RANDOM = new SecureRandom();

    private GeoUtils() {
    }

    /** 하버사인 공식. 기획서 8장 SQL과 같은 식. */
    public static double distanceMeters(double lat1, double lng1, double lat2, double lng2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLng / 2), 2);
        return EARTH_RADIUS_M * 2 * Math.asin(Math.min(1, Math.sqrt(a)));
    }

    /** (lat, lng)에서 bearingDeg 방향(북=0, 시계방향)으로 distanceM 떨어진 점 */
    public static double[] offset(double lat, double lng, double distanceM, double bearingDeg) {
        double δ = distanceM / EARTH_RADIUS_M;
        double θ = Math.toRadians(bearingDeg);
        double φ1 = Math.toRadians(lat);
        double λ1 = Math.toRadians(lng);
        double φ2 = Math.asin(Math.sin(φ1) * Math.cos(δ) + Math.cos(φ1) * Math.sin(δ) * Math.cos(θ));
        double λ2 = λ1 + Math.atan2(Math.sin(θ) * Math.sin(δ) * Math.cos(φ1), Math.cos(δ) - Math.sin(φ1) * Math.sin(φ2));
        return new double[]{Math.toDegrees(φ2), ((Math.toDegrees(λ2) + 540) % 360) - 180};
    }

    /**
     * 400m 단계 안개 원의 중심. 캡슐에서 임의 방향으로 50~150m 떨어진 점이라
     * 반경 200m 안개 원 안에 캡슐이 항상 들어간다. 묻을 때 한 번만 정해 저장한다.
     */
    public static double[] randomFogCenter(double lat, double lng) {
        double distance = 50 + RANDOM.nextDouble() * 100;
        double bearing = RANDOM.nextDouble() * 360;
        return offset(lat, lng, distance, bearing);
    }
}
