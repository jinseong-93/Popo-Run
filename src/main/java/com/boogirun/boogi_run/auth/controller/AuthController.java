package com.boogirun.boogi_run.auth.controller;

import com.boogirun.boogi_run.auth.dto.KakaoLoginRequest;
import com.boogirun.boogi_run.auth.dto.LoginResponse;
import com.boogirun.boogi_run.auth.service.AuthService;
import com.boogirun.boogi_run.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/kakao")
    public ApiResponse<LoginResponse> kakaoLogin(@Valid @RequestBody KakaoLoginRequest request) {
        return ApiResponse.ok(authService.kakaoLogin(request));
    }
}
