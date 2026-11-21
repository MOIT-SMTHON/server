package com.moit.server.push;

import com.moit.server.capsule.CapsuleBuriedEvent;
import com.moit.server.capsule.CapsuleOpenedEvent;
import com.moit.server.capsule.Visibility;
import com.moit.server.follow.FollowRepository;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.List;
import java.util.Map;

/**
 * 웹 푸시를 보낼 때 (커밋된 뒤, 요청과 따로 비동기로):
 *  - 친구가 나에게 보이는 추억을 묻었을 때. 위치는 알리지 않는다 (직접 찾아가는 경험을 지키려고)
 *  - 친구가 내 추억을 처음 열었을 때
 */
@Component
@RequiredArgsConstructor
public class PushNotifier {

    private final PushSender sender;
    private final FollowRepository followRepository;
    private final UserRepository userRepository;

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void onBuried(CapsuleBuriedEvent e) {
        if (!sender.enabled() || e.visibility() == Visibility.PRIVATE) return;
        List<Long> recipients = e.visibility() == Visibility.SELECTED
                ? e.viewerIds()
                : followRepository.findFriends(e.ownerId()).stream().map(User::getId).toList();
        String name = nickname(e.ownerId());
        sender.sendToUsers(recipients, Map.of(
                "title", name + "님이 새 추억을 묻었어요",
                "body", "어디에 묻었는지는 비밀이에요. 근처를 지나가면 지도에 나타나요.",
                "url", "/",
                "tag", "buried-" + e.capsuleId()));
    }

    @Async
    @TransactionalEventListener(fallbackExecution = true)
    public void onOpened(CapsuleOpenedEvent e) {
        if (!sender.enabled() || e.ownerId().equals(e.openerId())) return;
        sender.sendToUsers(List.of(e.ownerId()), Map.of(
                "title", nickname(e.openerId()) + "님이 내 추억을 열었어요",
                "body", "누가 언제 열었는지 확인해 보세요.",
                "url", "/capsules/" + e.capsuleId(),
                "tag", "opened-" + e.capsuleId() + "-" + e.openerId()));
    }

    private String nickname(Long userId) {
        return userRepository.findById(userId).map(User::getNickname).orElse("친구");
    }
}
