package com.boogirun.boogi_run.auth.dto;

public record LoginResponse(
        String accessToken,
        Long userId,
        String nickname,
        boolean isNewUser
) {
}
