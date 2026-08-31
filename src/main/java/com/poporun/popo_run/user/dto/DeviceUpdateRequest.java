package com.poporun.popo_run.user.dto;

import com.poporun.popo_run.user.entity.DeviceOs;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 푸시 알림용 디바이스 정보 등록/갱신 요청
public record DeviceUpdateRequest(
        @Schema(description = "푸시 디바이스 토큰 (FCM 등)", example = "fcm-device-token")
        @NotBlank(message = "deviceToken은 필수입니다.")
        @Size(max = 255, message = "deviceToken은 255자 이하여야 합니다.")
        String deviceToken,

        @Schema(description = "디바이스 OS", example = "ANDROID")
        @NotNull(message = "deviceOs는 필수입니다.")
        DeviceOs deviceOs
) {
}
