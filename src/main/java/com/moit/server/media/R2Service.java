package com.moit.server.media;

import com.moit.server.common.config.R2Properties;
import com.moit.server.common.error.BusinessException;
import com.moit.server.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.util.Optional;

/** R2 서명 URL 발급과 업로드 확인. 버킷은 비공개이고 모든 접근은 서명 URL로만. */
@Service
@RequiredArgsConstructor
public class R2Service {

    private final S3Presigner presigner;
    private final S3Client client;
    private final R2Properties props;

    /** 브라우저가 PUT할 URL. Content-Type과 Content-Length가 서명에 포함되어 다른 파일로 바꿔 올릴 수 없다. */
    public String presignPut(String objectKey, String mimeType, long sizeBytes) {
        requireConfigured();
        PutObjectRequest put = PutObjectRequest.builder()
                .bucket(props.bucket())
                .key(objectKey)
                .contentType(mimeType)
                .contentLength(sizeBytes)
                .build();
        return presigner.presignPutObject(PutObjectPresignRequest.builder()
                .signatureDuration(props.uploadExpiration())
                .putObjectRequest(put)
                .build()).url().toString();
    }

    public String presignGet(String objectKey) {
        requireConfigured();
        GetObjectRequest get = GetObjectRequest.builder().bucket(props.bucket()).key(objectKey).build();
        return presigner.presignGetObject(GetObjectPresignRequest.builder()
                .signatureDuration(props.downloadExpiration())
                .getObjectRequest(get)
                .build()).url().toString();
    }

    /** 실제로 올라간 파일 정보. 없으면 empty. */
    public Optional<HeadObjectResponse> head(String objectKey) {
        requireConfigured();
        try {
            return Optional.of(client.headObject(HeadObjectRequest.builder().bucket(props.bucket()).key(objectKey).build()));
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        } catch (S3Exception e) {
            if (e.statusCode() == 404) return Optional.empty();
            throw e;
        }
    }

    public long uploadExpiresInSec() {
        return props.uploadExpiration().toSeconds();
    }

    private void requireConfigured() {
        if (!props.configured()) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "파일 저장소(R2) 설정이 없어요");
        }
    }
}
