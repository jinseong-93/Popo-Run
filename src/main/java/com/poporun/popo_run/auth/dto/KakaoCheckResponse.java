package com.poporun.popo_run.auth.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record KakaoCheckResponse(
        @Schema(description = "가입 여부 (true=이미 가입된 회원, false=미가입)", example = "false")
        boolean registered,

        @Schema(description = "재가입 가능 시각 — 탈퇴 후 쿨다운 중일 때만 내려옵니다. "
                + "값이 있으면 지금 가입할 수 없으므로 약관 화면 대신 안내 화면을 띄우세요.",
                example = "2026-09-03T14:22:10")
        @JsonInclude(JsonInclude.Include.NON_NULL)
        LocalDateTime rejoinableAt
) {
    public static KakaoCheckResponse member() {
        return new KakaoCheckResponse(true, null);
    }

    public static KakaoCheckResponse nonMember() {
        return new KakaoCheckResponse(false, null);
    }

    // 탈퇴 후 쿨다운 중 — 미가입이지만 지금은 가입도 불가
    public static KakaoCheckResponse blockedUntil(LocalDateTime rejoinableAt) {
        return new KakaoCheckResponse(false, rejoinableAt);
    }
}
