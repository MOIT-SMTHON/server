package com.moit.server.user.notification;

/**
 * 알림 켜기/끄기. 계정 단위라 어느 기기에서 바꿔도 같다.
 * 요청(PATCH)에서는 null인 칸은 그대로 둔다.
 * buried: 묻기 알림을 없애서 더 쓰지 않는다. 배포된 웹과의 호환을 위해 응답에 null로만 남긴다 (PATCH 값은 무시).
 */
public record NotificationSettings(Boolean follow, Boolean buried, Boolean opened) {
}
