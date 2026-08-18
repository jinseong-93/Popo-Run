package com.poporun.popo_run.auth.dto;

import com.poporun.popo_run.user.entity.DeviceOs;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

// 앱 인가 코드 로그인 — 카카오가 redirect_uri로 돌려준 인가 코드로 로그인/가입한다.
// 액세스 토큰 대신 인가 코드를 받는 점만 다르고 나머지는 KakaoLoginRequest와 같다.
public record KakaoCodeLoginRequest(
        @Schema(description = "카카오 인가 코드 (redirect_uri의 code 파라미터)", example = "aBcD1234...")
        @NotBlank(message = "인가 코드는 필수입니다.")
        String code,

        @Schema(description = "약관 동의 (신규 가입 시 필수, 기존 회원이면 무시). 생략하고 신규 가입이면 400")
        @Valid
        ConsentRequest consents,

        @Schema(description = "푸시 알림용 디바이스 토큰 (선택, 없으면 device 저장 생략)", example = "fcm-device-token")
        String deviceToken,

        @Schema(description = "디바이스 OS (선택)")
        DeviceOs deviceOs
) {
}
