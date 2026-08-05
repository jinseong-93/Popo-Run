package com.poporun.popo_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

// 백오피스 웹 로그인 — 카카오가 redirect_uri로 돌려준 인가 코드
public record KakaoWebLoginRequest(
        @Schema(description = "카카오 인가 코드 (redirect_uri의 code 파라미터)", example = "aBcD1234...")
        @NotBlank(message = "인가 코드는 필수입니다.")
        String code
) {
}
