package com.moit.server.capsule;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** visibility = SELECTED 캡슐을 볼 수 있는 친구 */
@Entity
@Table(name = "capsule_viewers")
@IdClass(CapsuleViewerId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CapsuleViewer {

    @Id
    @Column(name = "capsule_id")
    private Long capsuleId;

    @Id
    @Column(name = "user_id")
    private Long userId;

    public CapsuleViewer(Long capsuleId, Long userId) {
        this.capsuleId = capsuleId;
        this.userId = userId;
    }
}
