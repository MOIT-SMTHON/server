package com.moit.server.capsule;

import com.moit.server.capsule.dto.KnownCapsulesResponse;
import com.moit.server.capsule.dto.MyCapsulesResponse;
import com.moit.server.capsule.dto.OpenedCapsulesResponse;
import com.moit.server.media.CapsuleMedia;
import com.moit.server.media.CapsuleMediaRepository;
import com.moit.server.media.MediaType;
import com.moit.server.media.R2Service;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 내가 묻은 추억, 내가 연 추억 목록 */
@Service
@RequiredArgsConstructor
public class MyCapsuleService {

    private static final int PREVIEW_LENGTH = 60;

    private final CapsuleRepository capsuleRepository;
    private final CapsuleMediaRepository mediaRepository;
    private final CapsuleOpenRepository openRepository;
    private final UserRepository userRepository;
    private final R2Service r2Service;

    /** 내가 묻은 캡슐 (최신순) */
    @Transactional(readOnly = true)
    public MyCapsulesResponse buried(Long me) {
        List<Capsule> capsules = capsuleRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(me);
        if (capsules.isEmpty()) return new MyCapsulesResponse(List.of());
        List<Long> ids = capsules.stream().map(Capsule::getId).toList();
        Map<Long, MediaSummary> media = summarizeMedia(ids);
        Map<Long, Long> openCounts = new HashMap<>();
        for (Object[] r : openRepository.countByCapsuleIds(ids)) {
            openCounts.put((Long) r[0], (Long) r[1]);
        }
        return new MyCapsulesResponse(capsules.stream().map(c -> {
            MediaSummary m = media.getOrDefault(c.getId(), MediaSummary.EMPTY);
            return new MyCapsulesResponse.Item(
                    c.getId(), c.getPlaceName(), c.getLat(), c.getLng(), c.getCreatedAt(),
                    c.getVisibility(), c.getLockType(), preview(c.getBody()),
                    m.photos(), m.videos(), m.audios(), m.thumbnailUrl(), openCounts.getOrDefault(c.getId(), 0L), c.getOpenAt());
        }).toList());
    }

    /** 내가 연 캡슐 (최근에 연 순) */
    @Transactional(readOnly = true)
    public OpenedCapsulesResponse opened(Long me) {
        List<Opened> rows = openedBy(me);
        if (rows.isEmpty()) return new OpenedCapsulesResponse(List.of());
        Map<Long, MediaSummary> media = summarizeMedia(rows.stream().map(r -> r.capsule().getId()).toList());
        Map<Long, User> owners = owners(rows.stream().map(r -> r.capsule().getOwnerId()).toList());
        return new OpenedCapsulesResponse(rows.stream().map(r -> {
            Capsule c = r.capsule();
            MediaSummary m = media.getOrDefault(c.getId(), MediaSummary.EMPTY);
            return new OpenedCapsulesResponse.Item(
                    c.getId(), c.getPlaceName(), c.getLat(), c.getLng(), c.getCreatedAt(), r.openedAt(),
                    owner(owners, c.getOwnerId()), preview(c.getBody()),
                    m.photos(), m.videos(), m.audios(), m.thumbnailUrl());
        }).toList());
    }

    /** 지도용: 내가 묻은 것 + 내가 연 것 전부 */
    @Transactional(readOnly = true)
    public KnownCapsulesResponse known(Long me) {
        List<Capsule> mine = capsuleRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(me);
        List<Opened> opened = openedBy(me);
        List<Long> ownerIds = new ArrayList<>(List.of(me));
        opened.forEach(o -> ownerIds.add(o.capsule().getOwnerId()));
        Map<Long, User> owners = owners(ownerIds);

        List<KnownCapsulesResponse.Item> items = new ArrayList<>();
        for (Capsule c : mine) {
            items.add(new KnownCapsulesResponse.Item(c.getId(), Stage.MINE, c.getLat(), c.getLng(), c.getPlaceName(),
                    owner(owners, me), c.getCreatedAt(), null, c.getOpenAt()));
        }
        for (Opened o : opened) {
            Capsule c = o.capsule();
            items.add(new KnownCapsulesResponse.Item(c.getId(), Stage.OPENED, c.getLat(), c.getLng(), c.getPlaceName(),
                    owner(owners, c.getOwnerId()), c.getCreatedAt(), o.openedAt(), null));
        }
        return new KnownCapsulesResponse(items);
    }

    private record Opened(Capsule capsule, Instant openedAt) {
    }

    private List<Opened> openedBy(Long me) {
        return openRepository.findOpenedBy(me).stream()
                .map(r -> new Opened((Capsule) r[0], (Instant) r[1]))
                .toList();
    }

    private record MediaSummary(int photos, int videos, int audios, String thumbnailUrl) {
        static final MediaSummary EMPTY = new MediaSummary(0, 0, 0, null);
    }

    /** 캡슐별 미디어 개수와 첫 사진 썸네일(1시간 서명 URL) */
    private Map<Long, MediaSummary> summarizeMedia(Collection<Long> capsuleIds) {
        Map<Long, List<CapsuleMedia>> byCapsule = mediaRepository.findByCapsuleIdInOrderBySortOrderAscIdAsc(capsuleIds)
                .stream().collect(Collectors.groupingBy(CapsuleMedia::getCapsuleId));
        Map<Long, MediaSummary> result = new HashMap<>();
        byCapsule.forEach((id, media) -> {
            String thumb = media.stream().filter(m -> m.getMediaType() == MediaType.PHOTO).findFirst()
                    .map(m -> r2Service.presignGet(m.getObjectKey())).orElse(null);
            result.put(id, new MediaSummary(count(media, MediaType.PHOTO), count(media, MediaType.VIDEO),
                    count(media, MediaType.AUDIO), thumb));
        });
        return result;
    }

    private Map<Long, User> owners(Collection<Long> ids) {
        return userRepository.findAllById(ids.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
    }

    private static UserResponse owner(Map<Long, User> owners, Long id) {
        User u = owners.get(id);
        return u == null ? null : UserResponse.from(u);
    }

    private static int count(List<CapsuleMedia> media, MediaType type) {
        return (int) media.stream().filter(m -> m.getMediaType() == type).count();
    }

    private static String preview(String body) {
        if (body == null) return null;
        return body.length() <= PREVIEW_LENGTH ? body : body.substring(0, PREVIEW_LENGTH) + "…";
    }
}
