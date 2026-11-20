package com.moit.server.capsule.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** answer: 질문이면 답, 비밀번호면 숫자 4자리, 잠금이 없으면 생략 */
public record OpenCapsuleRequest(
        @NotNull(message = "현재 위치가 필요해요") @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull(message = "현재 위치가 필요해요") @DecimalMin("-180") @DecimalMax("180") Double lng,
        @PositiveOrZero Double accuracy,
        @Size(max = 50) String answer
) {
}
