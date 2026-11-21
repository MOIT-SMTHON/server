package com.moit.server.user;

import com.moit.server.common.config.R2Properties;
import com.moit.server.media.R2Service;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 프로필 사진 object key → 1시간짜리 서명 URL.
 * 사용자 요약(UserResponse)이 여러 곳에서 정적 팩토리로 만들어져서, 시작할 때 정적 참조를 한 번 연결한다.
 * 서명은 서버 안에서 계산만 하므로(R2 호출 없음) 목록마다 붙여도 비용이 작다.
 */
@Component
@RequiredArgsConstructor
public class ProfileImages {

    private static volatile ProfileImages instance;

    private final R2Service r2Service;
    private final R2Properties r2Properties;

    @PostConstruct
    void register() {
        instance = this;
    }

    public static String urlOf(User user) {
        return user == null ? null : urlOfKey(user.getProfileImageKey());
    }

    /** 엔티티 없이 조회한 목록(JDBC)용 */
    public static String urlOfKey(String key) {
        ProfileImages p = instance;
        if (key == null || p == null || !p.r2Properties.configured()) return null;
        return p.r2Service.presignGet(key);
    }

    /** 내 프로필 사진만 내 프로필에 붙일 수 있게 키에 사용자 id를 넣는다 */
    public static String objectKeyPrefix(Long userId) {
        return "profiles/" + userId + "/";
    }
}
