package com.moit.server.user;

import com.moit.server.capsule.CapsuleOpenRepository;
import com.moit.server.capsule.CapsuleRepository;
import com.moit.server.capsule.MyCapsuleService;
import com.moit.server.capsule.dto.MyCapsulesResponse;
import com.moit.server.capsule.dto.OpenedCapsulesResponse;
import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.common.security.LoginUser;
import com.moit.server.user.dto.MeResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final CapsuleRepository capsuleRepository;
    private final CapsuleOpenRepository openRepository;
    private final MyCapsuleService myCapsuleService;

    @GetMapping
    @Transactional(readOnly = true)
    public MeResponse me(@LoginUser Long me) {
        User user = userRepository.findById(me).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        var stats = new MeResponse.Stats(
                capsuleRepository.countByOwnerId(me),
                openRepository.countByUserId(me),
                openRepository.countDistinctOpenersOfOwner(me));
        return new MeResponse(user.getId(), user.getLoginId(), user.getNickname(), null, stats);
    }

    /** 내가 묻은 캡슐 목록 (최신순) */
    @GetMapping("/capsules")
    public MyCapsulesResponse myCapsules(@LoginUser Long me) {
        return myCapsuleService.buried(me);
    }

    /** 내가 연 추억 목록 (최근에 연 순). 친구가 끊겨도 남는다. */
    @GetMapping("/opened")
    public OpenedCapsulesResponse opened(@LoginUser Long me) {
        return myCapsuleService.opened(me);
    }
}
