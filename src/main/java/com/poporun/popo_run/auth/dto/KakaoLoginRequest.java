package com.poporun.popo_run.auth.dto;

import com.poporun.popo_run.user.entity.DeviceOs;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record KakaoLoginRequest(
        @Schema(description = "카카오 액세스 토큰 (필수)", example = "kakao-access-token")
        @NotBlank(message = "카카오 액세스 토큰은 필수입니다.")
        String accessToken,

        @Schema(description = "약관 동의 (신규 가입 시 필수, 기존 회원이면 무시). 생략하고 신규 가입이면 400")
        @Valid
        ConsentRequest consents,

        @Schema(description = "푸시 알림용 디바이스 토큰 (선택, 없으면 device 저장 생략)", example = "fcm-device-token")
        String deviceToken,

        @Schema(description = "디바이스 OS (선택)")
        DeviceOs deviceOs
) {
}
