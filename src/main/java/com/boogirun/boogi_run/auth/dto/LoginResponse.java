package com.boogirun.boogi_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record LoginResponse(
        @Schema(description = "JWT 액세스 토큰 (이후 Authorization: Bearer 로 사용)", example = "eyJhbGciOiJIUzI1NiJ9...")
        String accessToken,
        @Schema(description = "회원 ID", example = "1")
        Long userId,
        @Schema(description = "닉네임", example = "부기러너")
        String nickname,
        @Schema(description = "신규 가입 여부 (true=이번 로그인에 신규 가입)", example = "false")
        boolean isNewUser
) {
}
