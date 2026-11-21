package com.moit.server.auth;

import com.moit.server.auth.dto.LoginRequest;
import com.moit.server.auth.dto.SignupRequest;
import com.moit.server.auth.dto.TokenResponse;
import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.common.security.JwtProvider;
import com.moit.server.user.User;
import com.moit.server.user.UserRepository;
import com.moit.server.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;

    /** BCrypt는 72바이트까지만 쓴다. 한글은 글자당 3바이트라 글자 수와 따로 검사한다. */
    private static final int BCRYPT_MAX_BYTES = 72;

    @Transactional
    public TokenResponse signup(SignupRequest req) {
        if (req.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "비밀번호가 너무 길어요 (한글은 24자까지)",
                    java.util.Map.of("field", "password"));
        }
        if (userRepository.existsByLoginId(req.loginId())) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        User user;
        try {
            user = userRepository.saveAndFlush(
                    new User(req.loginId(), passwordEncoder.encode(req.password()), req.nickname().trim()));
        } catch (DataIntegrityViolationException e) {
            throw new BusinessException(ErrorCode.DUPLICATE_LOGIN_ID);
        }
        return new TokenResponse(jwtProvider.issue(user.getId()), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest req) {
        if (req.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        User user = userRepository.findByLoginId(req.loginId())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BusinessException(ErrorCode.LOGIN_FAILED));
        return new TokenResponse(jwtProvider.issue(user.getId()), UserResponse.from(user));
    }

    /** 탈퇴 등으로 사용자가 없으면 401 → 클라이언트가 로그아웃한다. */
    @Transactional(readOnly = true)
    public TokenResponse refresh(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        return new TokenResponse(jwtProvider.issue(user.getId()), UserResponse.from(user));
    }
}
