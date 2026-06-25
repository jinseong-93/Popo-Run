package com.boogirun.boogi_run.user.dto;

import com.boogirun.boogi_run.user.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

public record UserMeResponse(
        @Schema(description = "회원 ID", example = "1")
        Long userId,
        @Schema(description = "닉네임", example = "부기러너")
        String nickname,
        @Schema(description = "프로필 이미지 URL", example = "https://k.kakaocdn.net/dn/.../profile.jpg")
        String profileImage
) {

    public static UserMeResponse from(User user) {
        return new UserMeResponse(user.getId(), user.getNickname(), user.getProfileImage());
    }
}
