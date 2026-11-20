package com.moit.server.capsule.dto;

import com.moit.server.capsule.LockType;
import com.moit.server.capsule.Visibility;
import com.moit.server.media.MediaType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record CreateCapsuleRequest(
        @NotNull(message = "현재 위치가 필요해요") @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull(message = "현재 위치가 필요해요") @DecimalMin("-180") @DecimalMax("180") Double lng,
        @PositiveOrZero Double accuracy,
        @Size(max = 50, message = "장소명은 50자까지예요") String placeName,
        @Size(max = 1000, message = "글은 1,000자까지예요") String body,
        @Size(max = 7, message = "미디어가 너무 많아요") List<@Valid MediaItem> media,
        @NotNull(message = "공개 범위를 골라 주세요") Visibility visibility,
        @Size(max = 100) List<Long> viewerIds,
        @Valid Lock lock,
        /** 시간 잠금 (여유 있으면). 이 시각 이후에만 열림 */
        Instant openAt
) {
    public record MediaItem(
            @NotNull MediaType mediaType,
            @NotBlank @Size(max = 255) String objectKey,
            @NotBlank String mimeType,
            @NotNull Long sizeBytes,
            Integer durationSec,
            Integer sortOrder
    ) {
    }

    /** { "type": "NONE" } | { "type": "QUESTION", "questionId", "answer" } | { "type": "PIN", "pin" } */
    public record Lock(
            @NotNull(message = "잠금 방식을 골라 주세요") LockType type,
            Short questionId,
            String answer,
            String pin
    ) {
    }
}
