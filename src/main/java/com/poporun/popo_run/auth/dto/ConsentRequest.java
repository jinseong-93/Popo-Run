package com.poporun.popo_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;

// 가입 시 약관 동의 — 필수 3종은 동의하지 않으면 가입 불가(400)
public record ConsentRequest(
        @Schema(description = "서비스 이용약관 동의 (필수, true여야 가입 가능)", example = "true")
        @AssertTrue(message = "서비스 이용약관에 동의해야 합니다.")
        boolean terms,

        @Schema(description = "개인정보 수집·이용 동의 (필수, true여야 가입 가능)", example = "true")
        @AssertTrue(message = "개인정보 수집·이용에 동의해야 합니다.")
        boolean privacy,

        @Schema(description = "위치기반서비스 이용약관 동의 (필수, true여야 가입 가능)", example = "true")
        @AssertTrue(message = "위치기반서비스 이용약관에 동의해야 합니다.")
        boolean location,

        @Schema(description = "마케팅 정보 수신 동의 (선택)", example = "false")
        boolean marketing,

        @Schema(description = "푸시 알림 수신 동의 (선택). 동의한 회원에게만 서버가 푸시를 보냅니다", example = "false")
        boolean push
) {
}
