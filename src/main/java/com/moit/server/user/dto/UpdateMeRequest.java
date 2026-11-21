package com.moit.server.user.dto;

import jakarta.validation.constraints.Size;

/**
 * 내 정보 수정. 보낸 값만 바꾼다.
 * profileImageKey: presign(purpose=PROFILE)으로 올린 사진의 key. removeProfileImage=true면 사진을 지운다.
 * bio: 소개 글 한 줄 (최대 80자). 빈 문자열이면 지운다. 줄바꿈은 공백으로 바꾼다.
 */
public record UpdateMeRequest(
        @Size(min = 1, max = 20, message = "닉네임은 1~20자예요") String nickname,
        @Size(max = 255) String profileImageKey,
        Boolean removeProfileImage,
        String bio
) {
}
