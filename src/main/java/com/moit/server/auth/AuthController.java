package com.moit.server.auth;

import com.moit.server.auth.dto.LoginRequest;
import com.moit.server.auth.dto.SignupRequest;
import com.moit.server.auth.dto.TokenResponse;
import com.moit.server.common.security.LoginUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    public TokenResponse signup(@Valid @RequestBody SignupRequest req) {
        return authService.signup(req);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    /** 로그인 유지: 유효한 토큰을 새 30일 토큰으로 바꿔 준다. 앱을 쓰는 동안은 만료되지 않게. */
    @PostMapping("/refresh")
    public TokenResponse refresh(@LoginUser Long userId) {
        return authService.refresh(userId);
    }
}
