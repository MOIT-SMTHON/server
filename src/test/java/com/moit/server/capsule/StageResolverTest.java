package com.moit.server.capsule;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class StageResolverTest {

    @Test
    void boundaries() {
        assertThat(StageResolver.resolve(false, false, 400.1, 0.0)).isEmpty();
        assertThat(StageResolver.resolve(false, false, 400, 0.0)).contains(Stage.FOG);
        assertThat(StageResolver.resolve(false, false, 200.1, 0.0)).contains(Stage.FOG);
        assertThat(StageResolver.resolve(false, false, 200, 0.0)).contains(Stage.REVEALED);
        assertThat(StageResolver.resolve(false, false, 100.1, 0.0)).contains(Stage.REVEALED);
        assertThat(StageResolver.resolve(false, false, 100, 0.0)).contains(Stage.OPENABLE);
        assertThat(StageResolver.resolve(false, false, 0, null)).contains(Stage.OPENABLE);
    }

    @Test
    void gpsAccuracyBonus_isCappedAt30m() {
        assertThat(StageResolver.openRadius(null)).isEqualTo(100);
        assertThat(StageResolver.openRadius(12.0)).isEqualTo(112);
        assertThat(StageResolver.openRadius(80.0)).isEqualTo(130);
        assertThat(StageResolver.openRadius(-5.0)).isEqualTo(100);
        assertThat(StageResolver.resolve(false, false, 125, 80.0)).contains(Stage.OPENABLE);
        assertThat(StageResolver.resolve(false, false, 131, 80.0)).contains(Stage.REVEALED);
    }

    @Test
    void mineAndOpened_winInside400m_only() {
        assertThat(StageResolver.resolve(true, false, 350, 0.0)).contains(Stage.MINE);
        assertThat(StageResolver.resolve(false, true, 350, 0.0)).contains(Stage.OPENED);
        assertThat(StageResolver.resolve(true, true, 50, 0.0)).contains(Stage.MINE);
        assertThat(StageResolver.resolve(true, false, 401, 0.0)).isEmpty();
    }
}
