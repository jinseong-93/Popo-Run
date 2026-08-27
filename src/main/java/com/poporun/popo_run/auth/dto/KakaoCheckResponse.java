package com.poporun.popo_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record KakaoCheckResponse(
        @Schema(description = "가입 여부 (true=이미 가입된 회원, false=미가입)", example = "false")
        boolean registered
) {
}
