package com.poporun.popo_run.auth.dto;

import com.poporun.popo_run.user.entity.DeviceOs;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

// 디바이스 토큰은 재발급 때마다 PUT /users/me/device로 갱신하는 게 기본이지만,
// 최초 등록 편의를 위해 로그인에도 함께 실어 보낼 수 있다 (둘 다 없으면 insert, 있으면 update).
public record KakaoLoginRequest(
        @Schema(description = "카카오 액세스 토큰 (필수)", example = "kakao-access-token")
        @NotBlank(message = "카카오 액세스 토큰은 필수입니다.")
        String accessToken,

        @Schema(description = "약관 동의 (신규 가입 시 필수, 기존 회원이면 무시). 생략하고 신규 가입이면 400")
        @Valid
        ConsentRequest consents,

        @Schema(description = "푸시 디바이스 토큰 (선택). deviceOs와 함께 보내면 devices에 upsert", example = "fcm-device-token")
        String deviceToken,

        @Schema(description = "디바이스 OS (선택, deviceToken과 함께)")
        DeviceOs deviceOs
) {
}
