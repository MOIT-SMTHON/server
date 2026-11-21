package com.moit.server.lock;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AnswerNormalizerTest {

    @Test
    void date6_acceptsSeparators_andRejectsBadDates() {
        assertThat(AnswerNormalizer.normalize(AnswerType.DATE6, null, "010816")).contains("010816");
        assertThat(AnswerNormalizer.normalize(AnswerType.DATE6, null, "24.03.15")).contains("240315");
        assertThat(AnswerNormalizer.normalize(AnswerType.DATE6, null, " 24-03-15 ")).contains("240315");
        assertThat(AnswerNormalizer.normalize(AnswerType.DATE6, null, "241315")).isEmpty();
        assertThat(AnswerNormalizer.normalize(AnswerType.DATE6, null, "2403150")).isEmpty();
        assertThat(AnswerNormalizer.normalize(AnswerType.DATE6, null, null)).isEmpty();
    }

    @Test
    void choice_mustMatchListExactly() {
        List<String> choices = List.of("ENFP", "ISTJ");
        assertThat(AnswerNormalizer.normalize(AnswerType.CHOICE, choices, " ENFP ")).contains("ENFP");
        assertThat(AnswerNormalizer.normalize(AnswerType.CHOICE, choices, "enfp")).isEmpty();
        assertThat(AnswerNormalizer.normalize(AnswerType.CHOICE, choices, "INTJ")).isEmpty();
    }

    @Test
    void pin_isExactlyFourDigits() {
        assertThat(AnswerNormalizer.normalizePin("0816")).contains("0816");
        assertThat(AnswerNormalizer.normalizePin("816")).isEmpty();
        assertThat(AnswerNormalizer.normalizePin("12a4")).isEmpty();
    }

    @org.junit.jupiter.api.Test
    void text_ignores_spaces_case_and_width() {
        org.assertj.core.api.Assertions.assertThat(AnswerNormalizer.normalizeText(" 제주 도 ")).contains("제주도");
        org.assertj.core.api.Assertions.assertThat(AnswerNormalizer.normalizeText("ＡＢｃ")).contains("abc");
        org.assertj.core.api.Assertions.assertThat(AnswerNormalizer.normalizeText("   ")).isEmpty();
        org.assertj.core.api.Assertions.assertThat(AnswerNormalizer.normalizeText("a".repeat(31))).isEmpty();
    }
}
