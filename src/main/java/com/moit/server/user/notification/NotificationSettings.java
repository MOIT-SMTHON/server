package com.moit.server.user.notification;

/**
 * 알림 켜기/끄기. 계정 단위라 어느 기기에서 바꿔도 같다.
 * 요청(PATCH)에서는 null인 칸은 그대로 둔다.
 */
public record NotificationSettings(Boolean follow, Boolean buried, Boolean opened) {
}
