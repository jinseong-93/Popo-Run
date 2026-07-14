package com.boogirun.boogi_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record TestLoginRequest(
        @Schema(description = "테스트 로그인 시크릿 코드 (백엔드에서 별도 전달)", example = "test-secret-code")
        @NotBlank(message = "secret은 필수입니다.")
        String secret
) {
}
