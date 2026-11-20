package com.moit.server.user;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.common.security.LoginUser;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    /** 내 정보. 통계(묻은 수/연 수/내 캡슐을 연 친구 수)는 캡슐 기능 구현 때 추가. */
    @GetMapping("/me")
    @Transactional(readOnly = true)
    public UserResponse me(@LoginUser Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        return UserResponse.from(user);
    }
}
