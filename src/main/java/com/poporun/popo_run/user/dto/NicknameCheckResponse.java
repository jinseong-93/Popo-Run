package com.poporun.popo_run.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// 닉네임 사용 가능 여부
public record NicknameCheckResponse(
        @Schema(description = "확인한 닉네임 (앞뒤 공백을 제거한 값 — 저장될 형태)", example = "포포러너")
        String nickname,

        @Schema(description = "사용 가능하면 true. 지금 내가 쓰는 닉네임도 true다", example = "true")
        boolean available
) {
}
