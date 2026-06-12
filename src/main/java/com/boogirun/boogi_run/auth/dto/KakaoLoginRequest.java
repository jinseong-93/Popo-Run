package com.boogirun.boogi_run.auth.dto;

import com.boogirun.boogi_run.user.entity.DeviceOs;
import jakarta.validation.constraints.NotBlank;

public record KakaoLoginRequest(
        @NotBlank(message = "카카오 액세스 토큰은 필수입니다.")
        String accessToken,

        // 푸시 토큰은 선택 — 없으면 device 저장을 건너뜀
        String deviceToken,
        DeviceOs deviceOs
) {
}
