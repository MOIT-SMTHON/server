package com.moit.server.push;

import lombok.extern.slf4j.Slf4j;
import nl.martijndwars.webpush.Encoding;
import nl.martijndwars.webpush.Notification;
import nl.martijndwars.webpush.PushService;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.security.Security;
import java.util.Collection;
import java.util.Map;

/** VAPID로 서명해 푸시 서비스(FCM·Apple·Mozilla)에 보낸다. 만료된 구독(404/410)은 지운다. */
@Slf4j
@Component
public class PushSender {

    private static final int TTL_SEC = 24 * 60 * 60;

    private final PushProperties props;
    private final PushSubscriptionRepository repository;
    private final ObjectMapper objectMapper;
    private final PushService pushService;

    public PushSender(PushProperties props, PushSubscriptionRepository repository, ObjectMapper objectMapper) {
        this.props = props;
        this.repository = repository;
        this.objectMapper = objectMapper;
        this.pushService = props.configured() ? createService(props) : null;
    }

    private static PushService createService(PushProperties p) {
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(new BouncyCastleProvider());
        }
        try {
            String subject = p.subject() == null || p.subject().isBlank() ? "https://moit.smthon.workers.dev" : p.subject();
            return new PushService(p.vapidPublicKey().trim(), p.vapidPrivateKey().trim(), subject);
        } catch (Exception e) {
            log.error("VAPID 키를 읽지 못해 웹 푸시를 끕니다: {}", e.getMessage());
            return null;
        }
    }

    public boolean enabled() {
        return pushService != null;
    }

    /** payload: { title, body, url, tag } → 서비스 워커가 알림으로 띄운다 */
    public void sendToUsers(Collection<Long> userIds, Map<String, Object> payload) {
        if (pushService == null || userIds.isEmpty()) return;
        byte[] bytes = objectMapper.writeValueAsBytes(payload);
        for (PushSubscriptionRepository.Row s : repository.findByUserIds(userIds)) {
            try {
                var res = pushService.send(new Notification(s.endpoint(), s.p256dh(), s.auth(), bytes, TTL_SEC), Encoding.AES128GCM);
                int status = res.getStatusLine().getStatusCode();
                if (status == 404 || status == 410) {
                    repository.deleteByEndpoint(s.endpoint());
                } else if (status >= 400) {
                    log.warn("push failed {} {}", status, hostOf(s.endpoint()));
                }
            } catch (Exception e) {
                log.warn("push error {}: {}", hostOf(s.endpoint()), e.toString());
            }
        }
    }

    private static String hostOf(String endpoint) {
        try {
            return java.net.URI.create(endpoint).getHost();
        } catch (Exception e) {
            return "?";
        }
    }
}
