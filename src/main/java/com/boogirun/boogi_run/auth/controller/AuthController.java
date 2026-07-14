package com.boogirun.boogi_run.auth.controller;

import com.boogirun.boogi_run.auth.dto.KakaoLoginRequest;
import com.boogirun.boogi_run.auth.dto.LoginResponse;
import com.boogirun.boogi_run.auth.dto.TestLoginRequest;
import com.boogirun.boogi_run.auth.service.AuthService;
import com.boogirun.boogi_run.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증", description = "카카오 로그인 및 JWT 발급")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "카카오 로그인",
            description = "카카오 액세스 토큰을 검증해 JWT를 발급합니다. 신규면 가입, 기존이면 로그인.")
    @PostMapping("/kakao")
    public ApiResponse<LoginResponse> kakaoLogin(@Valid @RequestBody KakaoLoginRequest request) {
        return ApiResponse.ok(authService.kakaoLogin(request));
    }

    @Operation(summary = "테스트 로그인 (개발용)",
            description = "카카오 없이 고정 테스트 계정으로 JWT를 발급합니다. 시크릿 코드가 일치해야 하며, 응답은 카카오 로그인과 동일합니다.")
    @PostMapping("/test-login")
    public ApiResponse<LoginResponse> testLogin(@Valid @RequestBody TestLoginRequest request) {
        return ApiResponse.ok(authService.testLogin(request));
    }
}
