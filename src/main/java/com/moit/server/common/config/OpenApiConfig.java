package com.moit.server.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Swagger UI: /swagger-ui.html — 오른쪽 위 Authorize에 accessToken을 넣으면 인증 API도 바로 호출 가능 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("MOIT API")
                        .version("v1")
                        .description("""
                                MOIT (MEMORY를 잇다) — 위치 기반 추억 캡슐 서비스 백엔드.
                                - 인증: Authorization: Bearer {accessToken} (가입·로그인·잠금 질문 목록 제외)
                                - 에러: { "code", "message", "data" }
                                - 시간: ISO 8601 (UTC), 거리: m
                                """))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
