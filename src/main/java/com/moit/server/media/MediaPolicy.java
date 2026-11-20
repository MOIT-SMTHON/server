package com.moit.server.media;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class MediaPolicy {

    private MediaPolicy() {
    }

    /** 한 캡슐에 담길 미디어의 종류별 개수 검사 */
    public static void checkCounts(List<MediaType> types) {
        Map<MediaType, Integer> counts = new EnumMap<>(MediaType.class);
        for (MediaType t : types) {
            counts.merge(t, 1, Integer::sum);
        }
        counts.forEach((type, count) -> {
            if (count > type.maxCount()) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, switch (type) {
                    case PHOTO -> "사진은 최대 5장이에요";
                    case VIDEO -> "동영상은 1개만 담을 수 있어요";
                    case AUDIO -> "음성은 1개만 담을 수 있어요";
                }, Map.of("mediaType", type.name()));
            }
        });
    }

    public static String checkFileAndGetExtension(MediaType type, String mimeType, long sizeBytes) {
        String ext = type.extensionFor(mimeType).orElseThrow(() -> new BusinessException(
                ErrorCode.VALIDATION_FAILED, "지원하지 않는 파일 형식이에요", Map.of("mimeType", String.valueOf(mimeType))));
        if (mimeType.length() > 50) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "지원하지 않는 파일 형식이에요");
        }
        if (sizeBytes <= 0 || sizeBytes > type.maxBytes()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "파일이 너무 커요",
                    Map.of("mediaType", type.name(), "maxBytes", type.maxBytes()));
        }
        return ext;
    }

    public static void checkDuration(MediaType type, Integer durationSec) {
        if (!type.hasDuration()) return;
        if (durationSec == null || durationSec <= 0 || durationSec > MediaType.MAX_DURATION_SEC) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "동영상·음성은 2분까지 담을 수 있어요",
                    Map.of("mediaType", type.name()));
        }
    }
}
