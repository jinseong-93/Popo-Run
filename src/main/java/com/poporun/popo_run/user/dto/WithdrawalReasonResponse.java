package com.poporun.popo_run.user.dto;

import com.poporun.popo_run.user.entity.WithdrawalReason;
import io.swagger.v3.oas.annotations.media.Schema;

// 탈퇴 화면에 뿌릴 사유 항목 — 코드와 표시 문구를 함께 준다
public record WithdrawalReasonResponse(
        @Schema(description = "사유 코드 (탈퇴 요청의 reason에 그대로 넣으세요)", example = "OTHER")
        String code,

        @Schema(description = "화면에 표시할 문구", example = "기타 (직접 입력)")
        String label,

        @Schema(description = "직접 입력칸이 필요한 항목인지 (true면 detail 입력칸을 띄우세요)", example = "true")
        boolean detailInput
) {
    public static WithdrawalReasonResponse from(WithdrawalReason reason) {
        return new WithdrawalReasonResponse(reason.name(), reason.getLabel(), reason.isDetailRequired());
    }
}
