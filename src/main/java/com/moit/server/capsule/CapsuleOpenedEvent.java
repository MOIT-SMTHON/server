package com.moit.server.capsule;

/** 친구가 내 캡슐을 처음 열었다 (웹 푸시로 묻은 사람에게 알림) */
public record CapsuleOpenedEvent(Long capsuleId, Long ownerId, Long openerId) {
}
