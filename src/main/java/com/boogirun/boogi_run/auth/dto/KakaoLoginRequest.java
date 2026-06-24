package com.boogirun.boogi_run.auth.dto;

import com.boogirun.boogi_run.user.entity.DeviceOs;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record KakaoLoginRequest(
        @Schema(description = "카카오 액세스 토큰 (필수)", example = "kakao-access-token")
        @NotBlank(message = "카카오 액세스 토큰은 필수입니다.")
        String accessToken,

        @Schema(description = "푸시 알림용 디바이스 토큰 (선택, 없으면 device 저장 생략)", example = "fcm-device-token")
        String deviceToken,

        @Schema(description = "디바이스 OS (선택)")
        DeviceOs deviceOs
) {
}
