package com.moit.server.capsule;

import com.moit.server.capsule.dto.CapsuleContentResponse;
import com.moit.server.capsule.dto.CreateCapsuleRequest;
import com.moit.server.capsule.dto.CreateCapsuleResponse;
import com.moit.server.capsule.dto.KnownCapsulesResponse;
import com.moit.server.capsule.dto.NearbyResponse;
import com.moit.server.capsule.dto.OpenCapsuleRequest;
import com.moit.server.capsule.dto.WatchResponse;
import com.moit.server.common.security.LoginUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/capsules")
@RequiredArgsConstructor
public class CapsuleController {

    private final CapsuleCommandService commandService;
    private final CapsuleQueryService queryService;
    private final CapsuleOpenService openService;
    private final MyCapsuleService myCapsuleService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateCapsuleResponse create(@LoginUser Long me, @Valid @RequestBody CreateCapsuleRequest req) {
        return commandService.create(me, req);
    }

    /** 화면용 주변 캡슐 (단계별). 프론트는 위치가 20m 이상 바뀌거나 10초가 지났을 때만 부른다. */
    @GetMapping("/nearby")
    public NearbyResponse nearby(@LoginUser Long me,
                                 @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
                                 @RequestParam @DecimalMin("-180") @DecimalMax("180") double lng,
                                 @RequestParam(required = false) Double accuracy) {
        return queryService.nearby(me, lat, lng, accuracy);
    }

    /** 지도용 "내가 아는 추억": 내가 묻은 것 + 내가 연 것, 거리와 상관없이 전부 */
    @GetMapping("/known")
    public KnownCapsulesResponse known(@LoginUser Long me) {
        return myCapsuleService.known(me);
    }

    /** 안드로이드 지오펜스용: 안 열었고 내 것이 아닌 캡슐, 10km 안 가까운 순 최대 100개 */
    @GetMapping("/watch")
    public WatchResponse watch(@LoginUser Long me,
                               @RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
                               @RequestParam @DecimalMin("-180") @DecimalMax("180") double lng) {
        return queryService.watch(me, lat, lng);
    }

    /** 잠금 확인 후 내용 열기 */
    @PostMapping("/{id}/open")
    public CapsuleContentResponse open(@LoginUser Long me, @PathVariable Long id, @Valid @RequestBody OpenCapsuleRequest req) {
        return openService.open(me, id, req);
    }

    /** 묻은 뒤 24시간 안에만: 글·장소명·공개 범위 고치기. 고친 내용을 돌려준다 */
    @org.springframework.web.bind.annotation.PatchMapping("/{id}")
    public CapsuleContentResponse update(@LoginUser Long me, @PathVariable Long id,
                                         @Valid @RequestBody com.moit.server.capsule.dto.UpdateCapsuleRequest req) {
        commandService.update(me, id, req);
        return openService.get(me, id);
    }

    /** 내가 묻었거나 이미 연 캡슐 다시 보기 (거리 무관) */
    @GetMapping("/{id}")
    public CapsuleContentResponse get(@LoginUser Long me, @PathVariable Long id) {
        return openService.get(me, id);
    }
}
