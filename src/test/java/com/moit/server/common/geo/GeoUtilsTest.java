package com.moit.server.common.geo;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class GeoUtilsTest {

    @Test
    void distance_seongsuToSeoulForest_isAbout1km() {
        // 성수역 → 서울숲역 (실제 약 1.0km)
        double d = GeoUtils.distanceMeters(37.5446, 127.0559, 37.5436, 127.0446);
        assertThat(d).isBetween(950.0, 1050.0);
    }

    @Test
    void offset_thenDistance_returnsSameDistance() {
        for (double bearing = 0; bearing < 360; bearing += 45) {
            double[] p = GeoUtils.offset(37.5446, 127.0559, 120, bearing);
            assertThat(GeoUtils.distanceMeters(37.5446, 127.0559, p[0], p[1])).isCloseTo(120.0, within(0.5));
        }
    }

    @RepeatedTest(200)
    void fogCenter_isAlways50to150m_soCapsuleStaysInside200mFog() {
        double[] fog = GeoUtils.randomFogCenter(37.5446, 127.0559);
        double d = GeoUtils.distanceMeters(37.5446, 127.0559, fog[0], fog[1]);
        assertThat(d).isBetween(49.9, 150.1);
    }
}
