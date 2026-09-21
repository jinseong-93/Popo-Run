package com.poporun.popo_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

// 웹 로그인 — 카카오가 redirect_uri로 돌려준 인가 코드
public record KakaoWebLoginRequest(
        @Schema(description = "카카오 인가 코드 (redirect_uri의 code 파라미터)", example = "aBcD1234...")
        @NotBlank(message = "인가 코드는 필수입니다.")
        String code,

        @Schema(description = "로그인 용도. 인가 URL을 받을 때와 같은 값이어야 한다. 생략 시 BACKOFFICE",
                example = "WITHDRAW")
        KakaoLoginPurpose purpose
) {
    // 백오피스가 purpose 없이 보내던 기존 요청을 그대로 받기 위한 기본값
    public KakaoWebLoginRequest {
        if (purpose == null) {
            purpose = KakaoLoginPurpose.BACKOFFICE;
        }
    }
}
