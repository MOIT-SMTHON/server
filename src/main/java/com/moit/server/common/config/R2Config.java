package com.moit.server.common.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/** Cloudflare R2 (S3 호환). 설정이 비어 있으면 빈 키로 만들어지고, 사용할 때 R2Service가 막는다. */
@Slf4j
@Configuration
public class R2Config {

    @Bean(destroyMethod = "close")
    public S3Client r2Client(R2Properties props) {
        warnIfMissing(props);
        return S3Client.builder()
                .endpointOverride(URI.create(endpoint(props)))
                .region(Region.of("auto"))
                .credentialsProvider(credentials(props))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                // R2는 SDK 기본 무결성 체크섬 헤더를 지원하지 않는 경우가 있어 필요할 때만 사용
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .build();
    }

    @Bean(destroyMethod = "close")
    public S3Presigner r2Presigner(R2Properties props) {
        return S3Presigner.builder()
                .endpointOverride(URI.create(endpoint(props)))
                .region(Region.of("auto"))
                .credentialsProvider(credentials(props))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }

    private static String endpoint(R2Properties props) {
        return props.configured() ? props.endpoint() : "https://r2-not-configured.invalid";
    }

    private static StaticCredentialsProvider credentials(R2Properties props) {
        String id = props.configured() ? props.accessKeyId() : "none";
        String secret = props.configured() ? props.secretAccessKey() : "none";
        return StaticCredentialsProvider.create(AwsBasicCredentials.create(id, secret));
    }

    private static void warnIfMissing(R2Properties props) {
        if (!props.configured()) {
            log.warn("R2 환경 변수(R2_ACCOUNT_ID, R2_ACCESS_KEY_ID, R2_SECRET_ACCESS_KEY, R2_BUCKET)가 비어 있어 업로드 기능이 동작하지 않습니다.");
        }
    }
}
