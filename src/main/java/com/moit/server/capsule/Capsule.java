package com.moit.server.capsule;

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
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "capsules")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Capsule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false)
    private Long ownerId;

    @Column(nullable = false)
    private double lat;

    @Column(nullable = false)
    private double lng;

    /** 400m 단계 안개 원 중심 (고정) */
    @Column(name = "fog_lat", nullable = false)
    private double fogLat;

    @Column(name = "fog_lng", nullable = false)
    private double fogLng;

    @Enumerated(EnumType.STRING)
    @Column(name = "location_source", nullable = false, length = 10)
    private LocationSource locationSource;

    /** PLACE일 때 카카오 장소 id (장소 데이터 자체는 저장하지 않음) */
    @Column(name = "kakao_place_id", length = 30)
    private String kakaoPlaceId;

    @Column(name = "place_name", length = 50)
    private String placeName;

    @Column(columnDefinition = "text")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Visibility visibility;

    @Enumerated(EnumType.STRING)
    @Column(name = "lock_type", nullable = false, length = 10)
    private LockType lockType;

    @Column(name = "question_id")
    private Short questionId;

    /** 질문 답 또는 PIN의 BCrypt */
    @Column(name = "answer_hash", length = 100)
    private String answerHash;

    @Column(name = "open_at")
    private Instant openAt;

    /** lock_type = CUSTOM일 때 묻은 사람이 직접 쓴 질문 */
    @Column(name = "custom_question", length = 100)
    private String customQuestion;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Builder
    private Capsule(Long ownerId, double lat, double lng, double fogLat, double fogLng,
                    LocationSource locationSource, String kakaoPlaceId, String placeName, String body,
                    Visibility visibility, LockType lockType, Short questionId, String answerHash, Instant openAt, String customQuestion) {
        this.ownerId = ownerId;
        this.lat = lat;
        this.lng = lng;
        this.fogLat = fogLat;
        this.fogLng = fogLng;
        this.locationSource = locationSource == null ? LocationSource.CURRENT : locationSource;
        this.kakaoPlaceId = kakaoPlaceId;
        this.placeName = placeName;
        this.body = body;
        this.visibility = visibility;
        this.lockType = lockType;
        this.questionId = questionId;
        this.answerHash = answerHash;
        this.openAt = openAt;
        this.customQuestion = customQuestion;
    }

    /** 묻은 뒤 24시간 동안만 고칠 수 있다 */
    public static final java.time.Duration EDIT_WINDOW = java.time.Duration.ofHours(24);

    public Instant editableUntil() {
        return createdAt == null ? null : createdAt.plus(EDIT_WINDOW);
    }

    public boolean isEditable(Instant now) {
        return createdAt != null && now.isBefore(editableUntil());
    }

    public void edit(String body, String placeName, Visibility visibility) {
        this.body = body;
        this.placeName = placeName;
        this.visibility = visibility;
        this.updatedAt = Instant.now();
    }
}
