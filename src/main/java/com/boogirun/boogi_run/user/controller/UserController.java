package com.boogirun.boogi_run.user.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.user.dto.UserMeResponse;
import com.boogirun.boogi_run.user.dto.UserUpdateRequest;
import com.boogirun.boogi_run.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "회원", description = "회원 정보 조회/수정")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "내 정보 조회",
            description = "JWT 인증된 사용자의 정보(userId, 닉네임, 이름, 이메일, 프로필)를 반환합니다.")
    @GetMapping("/me")
    public ApiResponse<UserMeResponse> me(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(userService.getMe(userId));
    }

    @Operation(summary = "내 정보 수정",
            description = "이름·이메일·닉네임 중 보낸 필드만 갱신합니다 (null·빈 문자열은 무시). "
                    + "온보딩(기본정보 입력)과 마이페이지 수정 모두 이 API를 사용합니다.")
    @PatchMapping("/me")
    public ApiResponse<UserMeResponse> updateMe(@AuthenticationPrincipal Long userId,
                                                @Valid @RequestBody UserUpdateRequest request) {
        return ApiResponse.ok(userService.updateMe(userId, request));
    }
}
