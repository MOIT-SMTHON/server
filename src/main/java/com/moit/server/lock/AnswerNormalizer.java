package com.moit.server.lock;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;

import java.util.List;
import java.util.Optional;

/**
 * 잠금 답을 저장·비교 전에 같은 모양으로 맞춘다 (기획서 9장 규칙).
 * DATE6: 숫자 6자리(YYMMDD, 구분자 . - / 공백은 제거), CHOICE: 선택지 문자열 그대로, PIN: 숫자 4자리.
 */
public final class AnswerNormalizer {

    private AnswerNormalizer() {
    }

    public static Optional<String> normalize(AnswerType type, List<String> choices, String raw) {
        if (raw == null) return Optional.empty();
        return switch (type) {
            case DATE6 -> {
                String digits = raw.replaceAll("[\\s./-]", "");
                yield isValidDate6(digits) ? Optional.of(digits) : Optional.empty();
            }
            case CHOICE -> {
                String v = raw.trim();
                yield choices != null && choices.contains(v) ? Optional.of(v) : Optional.empty();
            }
            case TEXT -> normalizeText(raw);
        };
    }

    public static final int TEXT_ANSWER_MAX = 30;

    /** 자유 입력 답: 전각/반각 통일(NFKC), 모든 공백 제거, 소문자. "제주 도" = "제주도", "ABC" = "abc" */
    public static Optional<String> normalizeText(String raw) {
        if (raw == null) return Optional.empty();
        String v = java.text.Normalizer.normalize(raw, java.text.Normalizer.Form.NFKC)
                .replaceAll("\\s+", "")
                .toLowerCase(java.util.Locale.ROOT);
        return v.isEmpty() || v.length() > TEXT_ANSWER_MAX ? Optional.empty() : Optional.of(v);
    }

    public static String requireText(String raw) {
        return normalizeText(raw).orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED,
                "답은 1~" + TEXT_ANSWER_MAX + "자로 입력해 주세요", java.util.Map.of("field", "lock.answer")));
    }

    public static Optional<String> normalizePin(String raw) {
        if (raw == null) return Optional.empty();
        String v = raw.trim();
        return v.matches("\\d{4}") ? Optional.of(v) : Optional.empty();
    }

    /** 묻을 때: 형식이 틀리면 400 */
    public static String requireAnswer(AnswerType type, List<String> choices, String raw) {
        return normalize(type, choices, raw).orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED,
                switch (type) {
                    case DATE6 -> "날짜는 숫자 6자리(예: 010816)로 입력해 주세요";
                    case CHOICE -> "선택지 중에서 골라 주세요";
                    case TEXT -> "답은 1~" + TEXT_ANSWER_MAX + "자로 입력해 주세요";
                },
                java.util.Map.of("field", "lock.answer")));
    }

    public static String requirePin(String raw) {
        return normalizePin(raw).orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED,
                "비밀번호는 숫자 4자리예요", java.util.Map.of("field", "lock.pin")));
    }

    private static boolean isValidDate6(String s) {
        if (!s.matches("\\d{6}")) return false;
        int month = Integer.parseInt(s.substring(2, 4));
        int day = Integer.parseInt(s.substring(4, 6));
        return month >= 1 && month <= 12 && day >= 1 && day <= 31;
    }
}
