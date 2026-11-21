package com.moit.server.capsule;

import com.moit.server.capsule.dto.CapsuleContentResponse;
import com.moit.server.capsule.dto.OpenCapsuleRequest;
import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.lock.AnswerNormalizer;
import com.moit.server.lock.LockQuestion;
import com.moit.server.lock.LockQuestionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/**
 * 캡슐 열기. 확인 순서: 볼 수 있는지(404/403) → 거리(422) → 시간 잠금(423 NOT_YET)
 * → 대기 중인지(423 LOCKED_OUT) → 답(400 WRONG_ANSWER, 5번 틀리면 30분 대기).
 * 내 캡슐·이미 연 캡슐은 위치·잠금 없이 바로 내용을 준다.
 */
@Service
@RequiredArgsConstructor
public class CapsuleOpenService {

    private final CapsuleRepository capsuleRepository;
    private final CapsuleQueryRepository queryRepository;
    private final LockQuestionRepository lockQuestionRepository;
    private final UnlockAttemptService unlockAttemptService;
    private final CapsuleContentAssembler assembler;
    private final PasswordEncoder passwordEncoder;
    private final org.springframework.context.ApplicationEventPublisher events;

    public CapsuleContentResponse open(Long me, Long capsuleId, OpenCapsuleRequest req) {
        CapsuleRow row = findVisible(me, capsuleId, req.lat(), req.lng());
        if (row.ownerId().equals(me) || row.opened()) {
            return assembler.assemble(me, capsuleId);
        }

        double radius = StageResolver.openRadius(req.accuracy());
        if (row.distance() > radius) {
            throw new BusinessException(ErrorCode.TOO_FAR,
                    Map.of("distance", (int) Math.round(row.distance()), "openRadius", (int) radius));
        }
        if (row.openAt() != null && row.openAt().isAfter(Instant.now())) {
            throw new BusinessException(ErrorCode.NOT_YET, Map.of("openAt", row.openAt().toString()));
        }

        Capsule capsule = capsuleRepository.findById(capsuleId).orElseThrow();
        String normalized = normalizeAnswer(capsule, req.answer());

        var result = unlockAttemptService.attempt(capsuleId, me,
                () -> capsule.getLockType() == LockType.NONE || passwordEncoder.matches(normalized, capsule.getAnswerHash()));

        return switch (result) {
            case UnlockAttemptService.Result.Success s -> {
                events.publishEvent(new CapsuleOpenedEvent(capsuleId, row.ownerId(), me));
                yield assembler.assemble(me, capsuleId);
            }
            case UnlockAttemptService.Result.Wrong w -> throw new BusinessException(ErrorCode.WRONG_ANSWER,
                    Map.of("remainingAttempts", w.remainingAttempts()));
            case UnlockAttemptService.Result.LockedOut l -> throw new BusinessException(ErrorCode.LOCKED_OUT,
                    Map.of("retryAfterSec", l.retryAfterSec()));
        };
    }

    /** 다시 보기: 내 캡슐이거나 이미 연 캡슐만. 거리는 보지 않는다. */
    public CapsuleContentResponse get(Long me, Long capsuleId) {
        CapsuleRow row = findVisible(me, capsuleId, 0, 0);
        if (!row.ownerId().equals(me) && !row.opened()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "아직 열지 않은 캡슐이에요");
        }
        return assembler.assemble(me, capsuleId);
    }

    private CapsuleRow findVisible(Long me, Long capsuleId, double lat, double lng) {
        Optional<CapsuleRow> row = queryRepository.findVisibleById(me, capsuleId, lat, lng);
        if (row.isPresent()) return row.get();
        if (capsuleRepository.existsById(capsuleId)) throw new BusinessException(ErrorCode.FORBIDDEN);
        throw new BusinessException(ErrorCode.NOT_FOUND, "캡슐을 찾을 수 없어요");
    }

    /**
     * 답 형식이 아예 틀리면(빈 값, 4자리가 아닌 PIN 등) 기회를 깎지 않고 400 VALIDATION_FAILED.
     * 형식은 맞는데 값이 틀리면 attempt()에서 WRONG_ANSWER로 센다.
     */
    private String normalizeAnswer(Capsule capsule, String answer) {
        return switch (capsule.getLockType()) {
            case NONE -> null;
            case PIN -> AnswerNormalizer.requirePin(answer);
            case CUSTOM -> {
                if (answer == null || answer.isBlank()) {
                    throw new BusinessException(ErrorCode.VALIDATION_FAILED, "답을 적어 주세요", Map.of("field", "answer"));
                }
                // 너무 긴 답도 틀린 답으로 센다 (형식 오류로 빠져나가 무한 시도하지 못하게)
                yield AnswerNormalizer.normalizeText(answer).orElse("");
            }
            case QUESTION -> {
                LockQuestion q = lockQuestionRepository.findById(capsule.getQuestionId()).orElseThrow();
                // CHOICE는 목록에 없는 값도 '틀린 답'으로 센다 (목록 밖 값으로 무한 시도 방지)
                if (q.getAnswerType() == com.moit.server.lock.AnswerType.CHOICE) {
                    if (answer == null || answer.isBlank()) {
                        throw new BusinessException(ErrorCode.VALIDATION_FAILED, "답을 골라 주세요", Map.of("field", "answer"));
                    }
                    yield answer.trim();
                }
                yield AnswerNormalizer.requireAnswer(q.getAnswerType(), q.getChoices(), answer);
            }
        };
    }
}
