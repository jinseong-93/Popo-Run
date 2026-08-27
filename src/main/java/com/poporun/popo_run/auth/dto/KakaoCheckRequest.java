package com.poporun.popo_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

// 가입 여부 확인 — 카카오 SDK가 발급한 액세스 토큰만 받는다 (가입도 로그인도 하지 않음)
public record KakaoCheckRequest(
        @Schema(description = "카카오 액세스 토큰 (필수)", example = "kakao-access-token")
        @NotBlank(message = "카카오 액세스 토큰은 필수입니다.")
        String accessToken
) {
}
