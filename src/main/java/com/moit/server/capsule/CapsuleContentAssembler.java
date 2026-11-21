package com.moit.server.capsule;

import com.moit.server.capsule.dto.CapsuleContentResponse;
import com.moit.server.media.CapsuleMedia;
import com.moit.server.media.CapsuleMediaRepository;
import com.moit.server.media.R2Service;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CapsuleContentAssembler {

    private final CapsuleRepository capsuleRepository;
    private final CapsuleMediaRepository mediaRepository;
    private final CapsuleOpenRepository openRepository;
    private final UserRepository userRepository;
    private final R2Service r2Service;
    private final CapsuleViewerRepository viewerRepository;
    private final com.moit.server.lock.LockQuestionRepository lockQuestionRepository;

    @Transactional(readOnly = true)
    public CapsuleContentResponse assemble(Long me, Long capsuleId) {
        Capsule c = capsuleRepository.findById(capsuleId).orElseThrow();
        boolean mine = c.getOwnerId().equals(me);
        User owner = userRepository.findById(c.getOwnerId()).orElse(null);

        List<CapsuleContentResponse.Media> media = mediaRepository.findByCapsuleIdOrderByMediaTypeAscSortOrderAscIdAsc(capsuleId)
                .stream()
                // 카드에 보이는 순서: 사진 → 동영상 → 음성, 같은 종류는 sortOrder순
                .sorted(java.util.Comparator.comparing((CapsuleMedia m) -> m.getMediaType().ordinal())
                        .thenComparing(CapsuleMedia::getSortOrder)
                        .thenComparing(CapsuleMedia::getId))
                .map(this::toMedia)
                .toList();

        List<CapsuleContentResponse.Opener> opens = null;
        if (mine) {
            List<CapsuleOpen> rows = openRepository.findByCapsuleIdOrderByOpenedAtDesc(capsuleId);
            Map<Long, User> users = userRepository.findAllById(rows.stream().map(CapsuleOpen::getUserId).toList())
                    .stream().collect(Collectors.toMap(User::getId, Function.identity()));
            opens = rows.stream()
                    .filter(o -> users.containsKey(o.getUserId()))
                    .map(o -> new CapsuleContentResponse.Opener(UserResponse.from(users.get(o.getUserId())), o.getOpenedAt()))
                    .toList();
        }

        List<UserResponse> viewers = null;
        String lockQuestion = null;
        if (mine) {
            if (c.getVisibility() == com.moit.server.capsule.Visibility.SELECTED) {
                viewers = userRepository.findAllById(viewerRepository.findByCapsuleId(capsuleId).stream()
                                .map(CapsuleViewer::getUserId).toList())
                        .stream().map(UserResponse::from).toList();
            }
            lockQuestion = switch (c.getLockType()) {
                case CUSTOM -> c.getCustomQuestion();
                case QUESTION -> c.getQuestionId() == null ? null
                        : lockQuestionRepository.findById(c.getQuestionId()).map(q -> q.getText()).orElse(null);
                default -> null;
            };
        }

        return new CapsuleContentResponse(
                c.getId(), c.getPlaceName(), c.getKakaoPlaceId(), c.getLat(), c.getLng(), c.getCreatedAt(),
                owner == null ? null : UserResponse.from(owner),
                c.getBody(), media,
                mine ? c.getVisibility() : null,
                mine ? c.getLockType() : null,
                opens,
                viewers,
                mine ? c.editableUntil() : null,
                lockQuestion,
                mine ? c.getOpenAt() : null);
    }

    private CapsuleContentResponse.Media toMedia(CapsuleMedia m) {
        return new CapsuleContentResponse.Media(m.getMediaType(), r2Service.presignGet(m.getObjectKey()),
                m.getMimeType(), m.getDurationSec(), m.getSortOrder());
    }
}
