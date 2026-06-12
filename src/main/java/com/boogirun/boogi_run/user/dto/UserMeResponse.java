package com.boogirun.boogi_run.user.dto;

import com.boogirun.boogi_run.user.entity.User;

public record UserMeResponse(
        Long userId,
        String nickname,
        String profileImage
) {

    public static UserMeResponse from(User user) {
        return new UserMeResponse(user.getId(), user.getNickname(), user.getProfileImage());
    }
}
