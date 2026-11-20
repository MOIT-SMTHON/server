package com.moit.server.capsule;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** 누가 어떤 캡슐을 열었는지 (읽기용 매핑, 기록은 UnlockAttemptRepository가 SQL로) */
@Entity
@Table(name = "capsule_opens")
@IdClass(CapsuleOpenId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CapsuleOpen {

    @Id
    @Column(name = "capsule_id")
    private Long capsuleId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "opened_at", nullable = false)
    private Instant openedAt;
}
