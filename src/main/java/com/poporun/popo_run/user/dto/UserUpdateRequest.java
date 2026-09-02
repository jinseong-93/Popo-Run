package com.poporun.popo_run.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

// 내 정보 수정 요청 — 보낸 필드만 갱신 (온보딩 제출·마이페이지 수정 공용)
public record UserUpdateRequest(
        @Schema(description = "이름 (선택, 보내면 갱신)", example = "홍길동")
        @Size(max = 50, message = "이름은 50자 이하여야 합니다.")
        String name,

        @Schema(description = "이메일 (선택, 보내면 갱신)", example = "runner@example.com")
        @Email(message = "이메일 형식이 올바르지 않습니다.")
        @Size(max = 100, message = "이메일은 100자 이하여야 합니다.")
        String email,

        @Schema(description = "닉네임 (선택, 보내면 갱신)", example = "포포러너")
        @Size(max = 50, message = "닉네임은 50자 이하여야 합니다.")
        String nickname,

        @Schema(description = "마케팅 정보 수신 동의 (선택, 보내면 동의/철회 반영)", example = "true")
        Boolean marketingAgreed,

        @Schema(description = "푸시 알림 수신 동의 (선택, 보내면 동의/철회 반영)", example = "true")
        Boolean pushAgreed,

        @Schema(description = "코스 이탈 알림 on/off (선택, 보내면 갱신). 이탈 감지·알림 표시는 앱이 하고 서버는 값만 보관합니다",
                example = "true")
        Boolean courseDeviationAlert
) {
}
