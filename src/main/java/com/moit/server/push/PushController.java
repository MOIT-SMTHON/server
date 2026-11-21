package com.moit.server.push;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.common.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;

/** 웹 푸시 구독. 아이폰은 홈 화면에 추가한 앱(iOS 16.4+)에서만 구독할 수 있다. */
@RestController
@RequestMapping("/api/push")
@RequiredArgsConstructor
public class PushController {

    /** 서버가 아무 주소로나 요청을 보내지 않게, 알려진 푸시 서비스 주소만 받는다 */
    private static final List<String> ALLOWED_HOST_SUFFIXES = List.of(
            ".googleapis.com", ".push.apple.com", ".mozilla.com", ".mozaws.net", ".notify.windows.com");

    private final PushSender sender;
    private final PushProperties props;
    private final PushSubscriptionRepository repository;

    /** 프론트가 구독할 때 쓰는 공개 키. enabled=false면 서버에 VAPID 키가 없음 */
    @GetMapping("/config")
    public Map<String, Object> config() {
        return sender.enabled()
                ? Map.of("enabled", true, "publicKey", props.vapidPublicKey().trim())
                : Map.of("enabled", false);
    }

    @PostMapping("/subscriptions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void subscribe(@LoginUser Long me, @Valid @RequestBody PushSubscribeRequest req) {
        if (!sender.enabled()) throw new BusinessException(ErrorCode.VALIDATION_FAILED, "서버에 알림 설정이 아직 없어요");
        checkEndpoint(req.endpoint());
        repository.upsert(me, req.endpoint(), req.keys().p256dh(), req.keys().auth());
    }

    @PostMapping("/unsubscribe")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unsubscribe(@LoginUser Long me, @Valid @RequestBody PushUnsubscribeRequest req) {
        repository.delete(me, req.endpoint());
    }

    private static void checkEndpoint(String endpoint) {
        try {
            URI uri = URI.create(endpoint);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase();
            if ("https".equals(uri.getScheme()) && ALLOWED_HOST_SUFFIXES.stream().anyMatch(s -> host.endsWith(s) || ("." + host).equals(s))) {
                return;
            }
        } catch (IllegalArgumentException ignored) {
            // 아래에서 400
        }
        throw new BusinessException(ErrorCode.VALIDATION_FAILED, "지원하지 않는 알림 주소예요", Map.of("field", "endpoint"));
    }
}
