package com.poporun.popo_run.user.dto;

import com.poporun.popo_run.user.entity.User;
import io.swagger.v3.oas.annotations.media.Schema;

public record UserMeResponse(
        @Schema(description = "회원 ID", example = "1")
        Long userId,
        @Schema(description = "닉네임", example = "포포러너")
        String nickname,
        @Schema(description = "이름 (온보딩 입력 전이면 null)", example = "홍길동")
        String name,
        @Schema(description = "이메일 (카카오 동의 시 가입 때 초기값, 미입력이면 null)", example = "runner@example.com")
        String email,
        @Schema(description = "프로필 이미지 URL", example = "https://k.kakaocdn.net/dn/.../profile.jpg")
        String profileImage,
        @Schema(description = "마케팅 정보 수신 동의 여부 (선택 약관)", example = "false")
        boolean marketingAgreed,
        @Schema(description = "푸시 알림 수신 동의 여부 (선택 약관)", example = "false")
        boolean pushAgreed,
        @Schema(description = "코스 이탈 알림 on/off (기본 true)", example = "true")
        boolean courseDeviationAlert
) {

    public static UserMeResponse from(User user) {
        return new UserMeResponse(user.getId(), user.getNickname(), user.getName(),
                user.getEmail(), user.getProfileImage(), user.getMarketingAgreedAt() != null,
                user.getPushAgreedAt() != null, user.isCourseDeviationAlert());
    }
}
