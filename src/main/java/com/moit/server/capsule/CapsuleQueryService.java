package com.moit.server.capsule;

import com.moit.server.capsule.dto.NearbyResponse;
import com.moit.server.capsule.dto.WatchResponse;
import com.moit.server.lock.LockQuestion;
import com.moit.server.lock.LockQuestionRepository;
import com.moit.server.lock.dto.LockQuestionResponse;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CapsuleQueryService {

    static final int NEARBY_LIMIT = 200;
    static final double WATCH_RADIUS_M = 10_000;
    static final int WATCH_LIMIT = 100;   // 안드로이드 지오펜스 한도

    private final CapsuleQueryRepository queryRepository;
    private final UserRepository userRepository;
    private final LockQuestionRepository lockQuestionRepository;

    @Transactional(readOnly = true)
    public NearbyResponse nearby(Long me, double lat, double lng, Double accuracy) {
        List<CapsuleRow> rows = queryRepository.findVisibleWithin(me, lat, lng, StageResolver.DISCOVER_RADIUS_M, NEARBY_LIMIT);

        Map<Long, User> owners = userRepository.findAllById(rows.stream().map(CapsuleRow::ownerId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        Map<Short, LockQuestion> questions = rows.stream().anyMatch(r -> r.questionId() != null)
                ? lockQuestionRepository.findAll().stream().collect(Collectors.toMap(LockQuestion::getId, Function.identity()))
                : Map.of();

        List<NearbyResponse.Item> items = new ArrayList<>();
        Integer nearest = null;
        for (CapsuleRow r : rows) {
            boolean mine = r.ownerId().equals(me);
            Stage stage = StageResolver.resolve(mine, r.opened(), r.distance(), accuracy).orElse(null);
            if (stage == null) continue;
            int distance = (int) Math.round(r.distance());
            if (!mine && !r.opened() && (nearest == null || distance < nearest)) {
                nearest = distance;
            }
            if (stage == Stage.FOG) {
                items.add(NearbyResponse.Item.fog(r.id(), distance,
                        new NearbyResponse.Fog(r.fogLat(), r.fogLng(), (int) StageResolver.FOG_RADIUS_M)));
                continue;
            }
            User owner = owners.get(r.ownerId());
            NearbyResponse.LockInfo lock = stage == Stage.OPENABLE ? lockInfo(r, questions) : null;
            items.add(NearbyResponse.Item.revealed(r.id(), stage, distance, r.lat(), r.lng(), r.placeName(),
                    owner == null ? null : UserResponse.from(owner), r.createdAt(), lock, r.openAt()));
        }
        return new NearbyResponse(items, nearest);
    }

    @Transactional(readOnly = true)
    public WatchResponse watch(Long me, double lat, double lng) {
        List<WatchResponse.Region> regions = queryRepository.findWatchable(me, lat, lng, WATCH_RADIUS_M, WATCH_LIMIT)
                .stream()
                .map(r -> new WatchResponse.Region(r.id(), r.lat(), r.lng(), (int) StageResolver.DISCOVER_RADIUS_M))
                .toList();
        return new WatchResponse(regions);
    }

    private static NearbyResponse.LockInfo lockInfo(CapsuleRow r, Map<Short, LockQuestion> questions) {
        if (r.lockType() == LockType.CUSTOM) {
            return new NearbyResponse.LockInfo(r.lockType().name(),
                    new LockQuestionResponse(null, r.customQuestion(), com.moit.server.lock.AnswerType.TEXT, null));
        }
        LockQuestion q = r.questionId() == null ? null : questions.get(r.questionId());
        return new NearbyResponse.LockInfo(r.lockType().name(), q == null ? null : LockQuestionResponse.from(q));
    }
}
