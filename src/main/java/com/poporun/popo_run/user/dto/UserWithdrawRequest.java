package com.poporun.popo_run.user.dto;

import com.poporun.popo_run.user.entity.WithdrawalReason;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 회원 탈퇴 요청 — 사유는 필수, 직접 입력은 기타(OTHER)일 때만 사용
public record UserWithdrawRequest(
        @Schema(description = "탈퇴 사유 (필수)", example = "OTHER")
        @NotNull(message = "탈퇴 사유는 필수입니다.")
        WithdrawalReason reason,

        @Schema(description = "직접 입력한 사유 (기타 선택 시, 최대 100자). 다른 사유면 무시됩니다",
                example = "원하는 코스가 부산에만 있어요")
        @Size(max = 100, message = "직접 입력은 100자 이하여야 합니다.")
        String detail
) {
}
