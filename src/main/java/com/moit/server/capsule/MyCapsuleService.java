package com.moit.server.capsule;

import com.moit.server.capsule.dto.MyCapsulesResponse;
import com.moit.server.media.CapsuleMedia;
import com.moit.server.media.CapsuleMediaRepository;
import com.moit.server.media.MediaType;
import com.moit.server.media.R2Service;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MyCapsuleService {

    private static final int PREVIEW_LENGTH = 60;

    private final CapsuleRepository capsuleRepository;
    private final CapsuleMediaRepository mediaRepository;
    private final CapsuleOpenRepository openRepository;
    private final R2Service r2Service;

    @Transactional(readOnly = true)
    public MyCapsulesResponse list(Long me) {
        List<Capsule> capsules = capsuleRepository.findByOwnerIdOrderByCreatedAtDescIdDesc(me);
        if (capsules.isEmpty()) return new MyCapsulesResponse(List.of());
        List<Long> ids = capsules.stream().map(Capsule::getId).toList();

        Map<Long, List<CapsuleMedia>> mediaByCapsule = mediaRepository.findByCapsuleIdInOrderBySortOrderAscIdAsc(ids)
                .stream().collect(Collectors.groupingBy(CapsuleMedia::getCapsuleId));
        Map<Long, Long> openCounts = new HashMap<>();
        for (Object[] r : openRepository.countByCapsuleIds(ids)) {
            openCounts.put((Long) r[0], (Long) r[1]);
        }

        return new MyCapsulesResponse(capsules.stream().map(c -> {
            List<CapsuleMedia> media = mediaByCapsule.getOrDefault(c.getId(), List.of());
            String thumbnail = media.stream().filter(m -> m.getMediaType() == MediaType.PHOTO).findFirst()
                    .map(m -> r2Service.presignGet(m.getObjectKey())).orElse(null);
            return new MyCapsulesResponse.Item(
                    c.getId(), c.getPlaceName(), c.getLat(), c.getLng(), c.getCreatedAt(),
                    c.getVisibility(), c.getLockType(), preview(c.getBody()),
                    count(media, MediaType.PHOTO), count(media, MediaType.VIDEO), count(media, MediaType.AUDIO),
                    thumbnail, openCounts.getOrDefault(c.getId(), 0L));
        }).toList());
    }

    private static int count(List<CapsuleMedia> media, MediaType type) {
        return (int) media.stream().filter(m -> m.getMediaType() == type).count();
    }

    private static String preview(String body) {
        if (body == null) return null;
        return body.length() <= PREVIEW_LENGTH ? body : body.substring(0, PREVIEW_LENGTH) + "…";
    }
}
