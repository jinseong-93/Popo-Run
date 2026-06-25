package com.boogirun.boogi_run.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI boogiRunOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Boogi-Run API")
                        .description("부산 갈맷길 러닝 가이드 앱 백엔드 API")
                        .version("v1"))
                // Swagger UI의 Authorize 버튼으로 JWT를 넣어 인증 API를 테스트할 수 있게 함
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }
}
