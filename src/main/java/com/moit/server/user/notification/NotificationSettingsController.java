package com.moit.server.user.notification;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.common.security.LoginUser;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 알림 종류별 켜기/끄기. 기기 구독(/api/push)과 별개로, 꺼 두면 그 종류는 어느 기기로도 보내지 않는다 */
@RestController
@RequestMapping("/api/me/notification-settings")
@RequiredArgsConstructor
public class NotificationSettingsController {

    private final NotificationSettingsRepository repository;

    @GetMapping
    public NotificationSettings get(@LoginUser Long me) {
        return repository.find(me).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
    }

    /** 바꿀 칸만 보낸다. 예: { "opened": false }. 바뀐 전체 설정을 돌려준다 */
    @PatchMapping
    @Transactional
    public NotificationSettings update(@LoginUser Long me, @RequestBody NotificationSettings req) {
        repository.update(me, req);
        return get(me);
    }
}
