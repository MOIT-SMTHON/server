package com.moit.server.capsule.dto;

import com.moit.server.capsule.LocationSource;
import com.moit.server.capsule.LockType;
import com.moit.server.capsule.Visibility;
import com.moit.server.media.MediaType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * lat, lng, accuracy = 내 현재 위치 (항상 필요).
 * location = 캡슐을 묻을 위치. 생략하거나 CURRENT면 현재 위치에 묻는다.
 * PIN·PLACE는 현재 위치에서 500m 안이어야 한다.
 */
public record CreateCapsuleRequest(
        @NotNull(message = "현재 위치가 필요해요") @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull(message = "현재 위치가 필요해요") @DecimalMin("-180") @DecimalMax("180") Double lng,
        @PositiveOrZero Double accuracy,
        @Valid Location location,
        @Size(max = 50, message = "장소명은 50자까지예요") String placeName,
        @Size(max = 1000, message = "글은 1,000자까지예요") String body,
        @Size(max = 7, message = "미디어가 너무 많아요") List<@Valid MediaItem> media,
        @NotNull(message = "공개 범위를 골라 주세요") Visibility visibility,
        @Size(max = 100) List<Long> viewerIds,
        @Valid Lock lock,
        /** 시간 잠금 (여유 있으면). 이 시각 이후에만 열림 */
        Instant openAt
) {
    /** { "source": "PIN", "lat", "lng" } | { "source": "PLACE", "lat", "lng", "kakaoPlaceId" } */
    public record Location(
            @NotNull(message = "위치를 정한 방법이 필요해요") LocationSource source,
            @DecimalMin("-90") @DecimalMax("90") Double lat,
            @DecimalMin("-180") @DecimalMax("180") Double lng,
            @Pattern(regexp = "^[0-9]{1,30}$", message = "카카오 장소 id가 올바르지 않아요") String kakaoPlaceId
    ) {
    }

    public record MediaItem(
            @NotNull MediaType mediaType,
            @NotBlank @Size(max = 255) String objectKey,
            @NotBlank String mimeType,
            @NotNull Long sizeBytes,
            Integer durationSec,
            @jakarta.validation.constraints.Min(0) @jakarta.validation.constraints.Max(100) Integer sortOrder
    ) {
    }

    /**
     * { "type": "NONE" } | { "type": "QUESTION", "questionId", "answer" } | { "type": "PIN", "pin" }
     * | { "type": "CUSTOM", "customQuestion", "answer" } (직접 쓴 질문, 답은 공백·대소문자 무시)
     */
    public record Lock(
            @NotNull(message = "잠금 방식을 골라 주세요") LockType type,
            Short questionId,
            String answer,
            String pin,
            @Size(max = 100, message = "질문은 100자까지예요") String customQuestion
    ) {
    }
}
