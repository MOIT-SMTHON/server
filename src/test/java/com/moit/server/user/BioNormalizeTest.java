package com.moit.server.user;

import com.moit.server.common.error.BusinessException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BioNormalizeTest {

    @Test
    void 줄바꿈은_공백으로_앞뒤공백은_제거() {
        assertThat(UserProfileService.normalizeBio("  안녕\n\n반가워\r\n요  ")).isEqualTo("안녕 반가워 요");
    }

    @Test
    void 빈값은_null() {
        assertThat(UserProfileService.normalizeBio("")).isNull();
        assertThat(UserProfileService.normalizeBio(" \n ")).isNull();
    }

    @Test
    void 이모지도_한글자로_80자까지() {
        assertThat(UserProfileService.normalizeBio("😀".repeat(80))).hasSize(160);
        assertThat(UserProfileService.normalizeBio("가".repeat(80))).hasSize(80);
        assertThatThrownBy(() -> UserProfileService.normalizeBio("가".repeat(81))).isInstanceOf(BusinessException.class);
    }
}
