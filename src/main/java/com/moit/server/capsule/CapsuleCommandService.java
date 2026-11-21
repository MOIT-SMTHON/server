package com.moit.server.capsule;

import com.moit.server.capsule.dto.CreateCapsuleRequest;
import com.moit.server.capsule.dto.CreateCapsuleResponse;
import com.moit.server.capsule.dto.UpdateCapsuleRequest;
import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.common.geo.GeoUtils;
import com.moit.server.follow.FollowService;
import com.moit.server.lock.AnswerNormalizer;
import com.moit.server.lock.LockQuestion;
import com.moit.server.lock.LockQuestionRepository;
import com.moit.server.media.CapsuleMedia;
import com.moit.server.media.CapsuleMediaRepository;
import com.moit.server.media.MediaPolicy;
import com.moit.server.media.R2Service;
import com.moit.server.media.UploadController;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** 캡슐 묻기 (기획서 6장, 9장 규칙, 10장 POST /capsules) */
@Service
@RequiredArgsConstructor
public class CapsuleCommandService {

    private final CapsuleRepository capsuleRepository;
    private final CapsuleMediaRepository mediaRepository;
    private final CapsuleViewerRepository viewerRepository;
    private final LockQuestionRepository lockQuestionRepository;
    private final FollowService followService;
    private final R2Service r2Service;
    private final PasswordEncoder passwordEncoder;
    private final org.springframework.context.ApplicationEventPublisher events;

    /** 장소 선택·좌표 지정으로 고를 수 있는 거리 (현재 위치 기준) */
    static final double MAX_PICK_DISTANCE_M = 500;

    private record ResolvedLocation(double lat, double lng, LocationSource source, String kakaoPlaceId) {
    }

    @Transactional
    public CreateCapsuleResponse create(Long me, CreateCapsuleRequest req) {
        ResolvedLocation loc = resolveLocation(req);
        String body = blankToNull(req.body());
        String placeName = blankToNull(req.placeName());
        List<CreateCapsuleRequest.MediaItem> media = req.media() == null ? List.of() : req.media();

        // 1. 글과 미디어가 모두 비면 저장 불가
        if (body == null && media.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "글이나 사진·동영상·음성 중 하나는 담아 주세요");
        }

        // 2. 미디어 검사: 개수, 형식·크기, 길이, 내 파일인지, 이미 쓰인 파일인지, 실제로 올라갔는지
        Map<String, HeadObjectResponse> uploaded = validateMedia(me, media);

        // 3. 공개 범위
        List<Long> viewerIds = checkedViewers(me, req.visibility(), req.viewerIds());

        // 4. 잠금
        CreateCapsuleRequest.Lock lock = req.lock() == null ? new CreateCapsuleRequest.Lock(LockType.NONE, null, null, null, null) : req.lock();
        Short questionId = null;
        String answerHash = null;
        String customQuestion = null;
        switch (lock.type()) {
            case NONE -> {
            }
            case QUESTION -> {
                if (lock.questionId() == null) {
                    throw new BusinessException(ErrorCode.VALIDATION_FAILED, "질문을 골라 주세요", Map.of("field", "lock.questionId"));
                }
                LockQuestion q = lockQuestionRepository.findById(lock.questionId())
                        .orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED, "없는 질문이에요",
                                Map.of("field", "lock.questionId")));
                questionId = q.getId();
                answerHash = passwordEncoder.encode(AnswerNormalizer.requireAnswer(q.getAnswerType(), q.getChoices(), lock.answer()));
            }
            case PIN -> answerHash = passwordEncoder.encode(AnswerNormalizer.requirePin(lock.pin()));
            case CUSTOM -> {
                customQuestion = blankToNull(lock.customQuestion());
                if (customQuestion == null) {
                    throw new BusinessException(ErrorCode.VALIDATION_FAILED, "질문을 적어 주세요", Map.of("field", "lock.customQuestion"));
                }
                answerHash = passwordEncoder.encode(AnswerNormalizer.requireText(lock.answer()));
            }
        }

        // 5. 시간 잠금 (선택)
        if (req.openAt() != null && !req.openAt().isAfter(Instant.now())) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "열리는 시각은 지금 이후여야 해요", Map.of("field", "openAt"));
        }

        // 6. 저장 (안개 원 중심은 여기서 한 번만 정함)
        double[] fog = GeoUtils.randomFogCenter(loc.lat(), loc.lng());
        Capsule capsule = capsuleRepository.save(Capsule.builder()
                .ownerId(me)
                .lat(loc.lat()).lng(loc.lng())
                .fogLat(fog[0]).fogLng(fog[1])
                .locationSource(loc.source())
                .kakaoPlaceId(loc.kakaoPlaceId())
                .placeName(placeName)
                .body(body)
                .visibility(req.visibility())
                .lockType(lock.type())
                .questionId(questionId)
                .answerHash(answerHash)
                .openAt(req.openAt())
                .customQuestion(customQuestion)
                .build());

        for (int i = 0; i < media.size(); i++) {
            CreateCapsuleRequest.MediaItem m = media.get(i);
            HeadObjectResponse head = uploaded.get(m.objectKey());
            mediaRepository.save(CapsuleMedia.builder()
                    .capsuleId(capsule.getId())
                    .mediaType(m.mediaType())
                    .objectKey(m.objectKey())
                    .mimeType(head.contentType())
                    .sizeBytes(head.contentLength())
                    .durationSec(m.mediaType().hasDuration() ? m.durationSec() : null)
                    .sortOrder((short) (m.sortOrder() != null ? m.sortOrder() : i))
                    .build());
        }
        for (Long viewerId : viewerIds) {
            viewerRepository.save(new CapsuleViewer(capsule.getId(), viewerId));
        }
        events.publishEvent(new CapsuleBuriedEvent(capsule.getId(), me, req.visibility(), viewerIds));
        return new CreateCapsuleResponse(capsule.getId());
    }

    /** 24시간 이내 수정: 내 캡슐만, 글·장소명·공개 범위 */
    @Transactional
    public void update(Long me, Long capsuleId, UpdateCapsuleRequest req) {
        Capsule capsule = capsuleRepository.findById(capsuleId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "캡슐을 찾을 수 없어요"));
        if (!capsule.getOwnerId().equals(me)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "내가 묻은 캡슐만 고칠 수 있어요");
        }
        if (!capsule.isEditable(Instant.now())) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "묻은 지 24시간이 지나 고칠 수 없어요",
                    Map.of("editableUntil", capsule.editableUntil().toString()));
        }
        String body = blankToNull(req.body());
        if (body == null && mediaRepository.countByCapsuleId(capsuleId) == 0) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "글이나 사진·동영상·음성 중 하나는 담아 주세요");
        }
        List<Long> viewerIds = checkedViewers(me, req.visibility(), req.viewerIds());
        capsule.edit(body, blankToNull(req.placeName()), req.visibility());
        viewerRepository.deleteByCapsuleId(capsuleId);
        for (Long viewerId : viewerIds) {
            viewerRepository.save(new CapsuleViewer(capsuleId, viewerId));
        }
    }

    /** SELECTED면 친구 1명 이상, 모두 서로 팔로우한 친구여야 한다. 다른 범위면 빈 목록 */
    private List<Long> checkedViewers(Long me, Visibility visibility, List<Long> requested) {
        if (visibility != Visibility.SELECTED) return List.of();
        List<Long> viewerIds = requested == null ? List.of() : requested.stream().distinct().toList();
        if (viewerIds.isEmpty()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "공개할 친구를 한 명 이상 골라 주세요",
                    Map.of("field", "viewerIds"));
        }
        if (viewerIds.contains(me) || !followService.areAllFriends(me, viewerIds)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "친구에게만 공개할 수 있어요");
        }
        return viewerIds;
    }

    /** 캡슐 위치 결정: 현재 위치 그대로, 또는 현재 위치에서 500m(+GPS 오차 최대 30m) 안의 핀·장소 */
    private ResolvedLocation resolveLocation(CreateCapsuleRequest req) {
        CreateCapsuleRequest.Location l = req.location();
        if (l == null || l.source() == LocationSource.CURRENT) {
            return new ResolvedLocation(req.lat(), req.lng(), LocationSource.CURRENT, null);
        }
        if (l.lat() == null || l.lng() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "묻을 위치를 지도에서 골라 주세요", Map.of("field", "location"));
        }
        String placeId = null;
        if (l.source() == LocationSource.PLACE) {
            if (l.kakaoPlaceId() == null) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "장소를 골라 주세요", Map.of("field", "location.kakaoPlaceId"));
            }
            placeId = l.kakaoPlaceId();
        }
        double distance = GeoUtils.distanceMeters(req.lat(), req.lng(), l.lat(), l.lng());
        double limit = MAX_PICK_DISTANCE_M + StageResolver.openRadius(req.accuracy()) - StageResolver.OPEN_RADIUS_M;
        if (distance > limit) {
            throw new BusinessException(ErrorCode.TOO_FAR, "지금 있는 곳에서 500m 안의 장소만 고를 수 있어요",
                    Map.of("distance", (int) Math.round(distance), "maxDistance", (int) MAX_PICK_DISTANCE_M));
        }
        return new ResolvedLocation(l.lat(), l.lng(), l.source(), placeId);
    }

    /** 반환: objectKey → R2에 실제로 올라간 파일 정보 (저장할 때 요청 값 대신 이 값을 쓴다) */
    private Map<String, HeadObjectResponse> validateMedia(Long me, List<CreateCapsuleRequest.MediaItem> media) {
        Map<String, HeadObjectResponse> result = new java.util.HashMap<>();
        if (media.isEmpty()) return result;
        MediaPolicy.checkCounts(media.stream().map(CreateCapsuleRequest.MediaItem::mediaType).toList());

        String prefix = UploadController.objectKeyPrefix(me);
        var keys = new HashSet<String>();
        for (CreateCapsuleRequest.MediaItem m : media) {
            MediaPolicy.checkFileAndGetExtension(m.mediaType(), m.mimeType(), m.sizeBytes());
            MediaPolicy.checkDuration(m.mediaType(), m.durationSec());
            if (!m.objectKey().startsWith(prefix) || m.objectKey().contains("..") || !keys.add(m.objectKey())) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "올린 파일 정보가 올바르지 않아요",
                        Map.of("objectKey", m.objectKey()));
            }
        }
        if (mediaRepository.existsByObjectKeyIn(keys)) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "이미 다른 캡슐에 담긴 파일이에요");
        }
        for (CreateCapsuleRequest.MediaItem m : media) {
            HeadObjectResponse head = r2Service.head(m.objectKey()).orElseThrow(() -> new BusinessException(
                    ErrorCode.VALIDATION_FAILED, "파일 업로드가 끝나지 않았어요", Map.of("objectKey", m.objectKey())));
            if (head.contentLength() == null || head.contentLength() > m.mediaType().maxBytes()) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "파일이 너무 커요", Map.of("objectKey", m.objectKey()));
            }
            String actualType = head.contentType();
            if (actualType == null || actualType.length() > 50 || m.mediaType().extensionFor(actualType).isEmpty()) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "올린 파일 형식이 맞지 않아요",
                        Map.of("objectKey", m.objectKey(), "mediaType", m.mediaType().name()));
            }
            result.put(m.objectKey(), head);
        }
        return result;
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
