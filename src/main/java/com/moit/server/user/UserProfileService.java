package com.moit.server.user;

import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import com.moit.server.media.MediaType;
import com.moit.server.media.R2Service;
import com.moit.server.user.dto.UpdateMeRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/** 닉네임·프로필 사진·소개 글 바꾸기 */
@Service
@RequiredArgsConstructor
public class UserProfileService {

    public static final int BIO_MAX = 80;

    private final UserRepository userRepository;
    private final R2Service r2Service;

    @Transactional
    public User update(Long me, UpdateMeRequest req) {
        User user = userRepository.findById(me).orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED));
        if (req.nickname() != null) {
            String nickname = req.nickname().trim();
            if (nickname.isEmpty()) {
                throw new BusinessException(ErrorCode.VALIDATION_FAILED, "닉네임을 입력해 주세요", Map.of("field", "nickname"));
            }
            user.changeNickname(nickname);
        }
        if (req.bio() != null) {
            user.changeBio(normalizeBio(req.bio()));
        }
        if (Boolean.TRUE.equals(req.removeProfileImage())) {
            user.changeProfileImageKey(null);
        } else if (req.profileImageKey() != null) {
            user.changeProfileImageKey(verifiedKey(me, req.profileImageKey()));
        }
        return user;
    }

    /** 줄바꿈·탭은 공백 하나로, 앞뒤 공백 제거. 비면 null(지움). 글자 수는 이모지도 1자로 센다 */
    static String normalizeBio(String raw) {
        String bio = raw.replaceAll("[\\r\\n\\t\\u2028\\u2029]+", " ").strip();
        if (bio.isEmpty()) return null;
        if (bio.codePointCount(0, bio.length()) > BIO_MAX) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "소개는 " + BIO_MAX + "자까지 쓸 수 있어요", Map.of("field", "bio"));
        }
        return bio;
    }

    /** 내 프로필 경로에 실제로 올라간 사진인지 확인 */
    private String verifiedKey(Long me, String key) {
        if (!key.startsWith(ProfileImages.objectKeyPrefix(me)) || key.contains("..")) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "올린 사진 정보가 올바르지 않아요", Map.of("field", "profileImageKey"));
        }
        var head = r2Service.head(key).orElseThrow(() -> new BusinessException(ErrorCode.VALIDATION_FAILED,
                "사진 업로드가 끝나지 않았어요", Map.of("field", "profileImageKey")));
        String type = head.contentType();
        if (type == null || MediaType.PHOTO.extensionFor(type).isEmpty()
                || head.contentLength() == null || head.contentLength() > MediaType.PHOTO.maxBytes()) {
            throw new BusinessException(ErrorCode.VALIDATION_FAILED, "사진 파일만 쓸 수 있어요", Map.of("field", "profileImageKey"));
        }
        return key;
    }
}
