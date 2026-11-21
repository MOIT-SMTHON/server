package com.moit.server.capsule.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moit.server.capsule.LockType;
import com.moit.server.capsule.Visibility;
import com.moit.server.media.MediaType;
import com.moit.server.user.dto.UserResponse;

import java.time.Instant;
import java.util.List;

/**
 * 열린 캡슐 내용 (추억 카드). 미디어 url은 1시간짜리 서명 URL.
 * visibility, lockType, opens는 내가 묻은 캡슐일 때만 들어간다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CapsuleContentResponse(
        Long id,
        String placeName,
        /** 장소 선택으로 묻었을 때 카카오 장소 id (프론트에서 카카오맵 장소 링크로 사용) */
        String kakaoPlaceId,
        double lat,
        double lng,
        Instant createdAt,
        UserResponse owner,
        String body,
        List<Media> media,
        Visibility visibility,
        LockType lockType,
        List<Opener> opens,
        /** 내 캡슐 + SELECTED일 때: 공개한 친구 */
        List<UserResponse> viewers,
        /** 내 캡슐일 때: 이 시각까지 고칠 수 있음 */
        Instant editableUntil,
        /** 내 캡슐일 때: 잠금 질문 (기본 질문 또는 직접 쓴 질문 문구) */
        String lockQuestion,
        /** 내 캡슐일 때: 시간 잠금 시각 (이 시각부터 친구에게 보인다) */
        Instant openAt
) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Media(MediaType mediaType, String url, String mimeType, Integer durationSec, int sortOrder) {
    }

    /** 내 캡슐을 연 사람 ("지민이 당신의 추억을 열었어요") */
    public record Opener(UserResponse user, Instant openedAt) {
    }
}
