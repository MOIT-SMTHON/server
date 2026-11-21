package com.moit.server.capsule.dto;

import com.moit.server.capsule.Visibility;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 묻은 뒤 24시간 안에만: 글, 장소명, 공개 범위를 통째로 바꾼다 (보낸 값이 새 값).
 * 위치·미디어·잠금은 바꿀 수 없다 (이미 근처까지 찾아온 친구의 경험이 달라지지 않게).
 */
public record UpdateCapsuleRequest(
        @Size(max = 50, message = "장소명은 50자까지예요") String placeName,
        @Size(max = 1000, message = "글은 1,000자까지예요") String body,
        @NotNull(message = "공개 범위를 골라 주세요") Visibility visibility,
        @Size(max = 100) List<Long> viewerIds
) {
}
