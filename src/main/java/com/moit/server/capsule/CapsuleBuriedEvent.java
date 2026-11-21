package com.moit.server.capsule;

import java.util.List;

/** 캡슐을 묻었다 (커밋 후 웹 푸시로 친구에게 알림) */
public record CapsuleBuriedEvent(Long capsuleId, Long ownerId, Visibility visibility, List<Long> viewerIds) {
}
