package com.moit.server.media;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "capsule_media")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CapsuleMedia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "capsule_id", nullable = false)
    private Long capsuleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "media_type", nullable = false, length = 5)
    private MediaType mediaType;

    @Column(name = "object_key", nullable = false)
    private String objectKey;

    @Column(name = "mime_type", nullable = false, length = 50)
    private String mimeType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "duration_sec")
    private Integer durationSec;

    @Column(name = "sort_order", nullable = false)
    private short sortOrder;

    @Builder
    private CapsuleMedia(Long capsuleId, MediaType mediaType, String objectKey, String mimeType, long sizeBytes,
                         Integer durationSec, short sortOrder) {
        this.capsuleId = capsuleId;
        this.mediaType = mediaType;
        this.objectKey = objectKey;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.durationSec = durationSec;
        this.sortOrder = sortOrder;
    }
}
