package com.moit.server.user.notification;

/** 알림 종류. column은 users 테이블의 켜기/끄기 칸 (SQL에 그대로 쓰므로 고정 값만) */
public enum NotificationType {
    FOLLOW("notify_follow"),
    BURIED("notify_buried"),
    OPENED("notify_opened");

    private final String column;

    NotificationType(String column) {
        this.column = column;
    }

    String column() {
        return column;
    }
}
