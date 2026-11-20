package com.moit.server.media;

import com.moit.server.common.security.LoginUser;
import com.moit.server.media.dto.PresignRequest;
import com.moit.server.media.dto.PresignResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * 미디어 올리기 1단계: 서명 URL 발급.
 * 프론트는 uploadUrl에 파일을 PUT(Content-Type = mimeType)한 뒤, objectKey로 캡슐을 만든다.
 */
@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class UploadController {

    private final R2Service r2Service;

    @PostMapping("/presign")
    public PresignResponse presign(@LoginUser Long me, @Valid @RequestBody PresignRequest req) {
        MediaPolicy.checkCounts(req.files().stream().map(PresignRequest.FileSpec::mediaType).toList());
        List<PresignResponse.Upload> uploads = req.files().stream().map(f -> {
            String ext = MediaPolicy.checkFileAndGetExtension(f.mediaType(), f.mimeType(), f.sizeBytes());
            String key = objectKeyPrefix(me) + UUID.randomUUID() + "." + ext;
            return new PresignResponse.Upload(key, r2Service.presignPut(key, f.mimeType(), f.sizeBytes()),
                    r2Service.uploadExpiresInSec());
        }).toList();
        return new PresignResponse(uploads);
    }

    /** 내 파일만 내 캡슐에 붙일 수 있게 키에 사용자 id를 넣는다. */
    public static String objectKeyPrefix(Long userId) {
        return "capsules/" + userId + "/";
    }
}
