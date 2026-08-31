package com.poporun.popo_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

// 푸시용 디바이스 정보는 별도 API(PUT /users/me/device)에서 받는다 —
// 로그인은 인증만 하고, 토큰은 앱이 발급받는 시점에 따로 보내는 게 자연스럽다.
public record KakaoLoginRequest(
        @Schema(description = "카카오 액세스 토큰 (필수)", example = "kakao-access-token")
        @NotBlank(message = "카카오 액세스 토큰은 필수입니다.")
        String accessToken,

        @Schema(description = "약관 동의 (신규 가입 시 필수, 기존 회원이면 무시). 생략하고 신규 가입이면 400")
        @Valid
        ConsentRequest consents
) {
}
