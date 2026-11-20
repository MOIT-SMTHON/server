package com.moit.server.media;

import java.util.Map;
import java.util.Optional;

/** 미디어 종류별 개수·크기·형식 정책 (기획서 6장, 10장) */
public enum MediaType {
    PHOTO(5, 10L * 1024 * 1024, Map.of(
            "image/jpeg", "jpg", "image/png", "png", "image/heic", "heic", "image/heif", "heif", "image/webp", "webp")),
    VIDEO(1, 200L * 1024 * 1024, Map.of(
            "video/mp4", "mp4", "video/quicktime", "mov")),
    AUDIO(1, 20L * 1024 * 1024, Map.of(
            "audio/mp4", "m4a", "audio/x-m4a", "m4a", "audio/aac", "aac", "audio/webm", "webm", "audio/ogg", "ogg"));

    public static final int MAX_DURATION_SEC = 120;

    private final int maxCount;
    private final long maxBytes;
    private final Map<String, String> extensions;

    MediaType(int maxCount, long maxBytes, Map<String, String> extensions) {
        this.maxCount = maxCount;
        this.maxBytes = maxBytes;
        this.extensions = extensions;
    }

    public int maxCount() {
        return maxCount;
    }

    public long maxBytes() {
        return maxBytes;
    }

    public boolean hasDuration() {
        return this != PHOTO;
    }

    /** "audio/webm;codecs=opus"처럼 파라미터가 붙어도 기본 형식으로 판단 */
    public Optional<String> extensionFor(String mimeType) {
        if (mimeType == null) return Optional.empty();
        String base = mimeType.split(";")[0].trim().toLowerCase();
        return Optional.ofNullable(extensions.get(base));
    }
}
