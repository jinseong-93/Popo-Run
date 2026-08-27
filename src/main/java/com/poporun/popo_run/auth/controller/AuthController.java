package com.poporun.popo_run.auth.controller;

import com.poporun.popo_run.auth.dto.KakaoCheckRequest;
import com.poporun.popo_run.auth.dto.KakaoCheckResponse;
import com.poporun.popo_run.auth.dto.KakaoLoginPurpose;
import com.poporun.popo_run.auth.dto.KakaoLoginRequest;
import com.poporun.popo_run.auth.dto.KakaoWebLoginRequest;
import com.poporun.popo_run.auth.dto.LoginResponse;
import com.poporun.popo_run.auth.service.AuthService;
import com.poporun.popo_run.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증", description = "카카오 로그인 및 JWT 발급")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "카카오 로그인",
            description = "카카오 액세스 토큰을 검증해 JWT를 발급합니다. 신규면 가입, 기존이면 로그인. "
                    + "신규 가입에는 약관 동의(consents)가 필수이며, 없으면 400을 반환하므로 동의 화면을 띄우고 재요청하면 됩니다.")
    @PostMapping("/kakao")
    public ApiResponse<LoginResponse> kakaoLogin(@Valid @RequestBody KakaoLoginRequest request) {
        return ApiResponse.ok(authService.kakaoLogin(request));
    }

    @Operation(summary = "카카오 가입 여부 확인",
            description = "카카오 액세스 토큰으로 이미 가입된 회원인지만 확인합니다. **가입도 로그인도 하지 않습니다.** "
                    + "`registered=false`면 약관 동의 화면을 띄운 뒤 `POST /auth/kakao`에 `consents`를 담아 호출하고, "
                    + "`true`면 곧바로 `POST /auth/kakao`를 호출해 로그인하면 됩니다.")
    @PostMapping("/kakao/check")
    public ApiResponse<KakaoCheckResponse> kakaoCheck(@Valid @RequestBody KakaoCheckRequest request) {
        return ApiResponse.ok(authService.checkRegistered(request.accessToken()));
    }

    @Operation(summary = "카카오 로그인 페이지 주소 (웹)",
            description = "브라우저를 보낼 카카오 인가 페이지 URL을 반환합니다. REST API 키가 프론트에 노출되지 않도록 서버가 생성합니다. "
                    + "`purpose`에 따라 로그인 후 돌아올 주소(redirect_uri)가 달라지며, "
                    + "**토큰 교환 때도 같은 `purpose`를 보내야 합니다.**")
    @GetMapping("/kakao/login-url")
    public ApiResponse<String> kakaoLoginUrl(
            @RequestParam(defaultValue = "BACKOFFICE") KakaoLoginPurpose purpose) {
        return ApiResponse.ok(authService.kakaoAuthorizeUrl(purpose));
    }

    @Operation(summary = "카카오 웹 로그인 (백오피스 · 탈퇴 페이지)",
            description = "카카오가 redirect_uri로 돌려준 인가 코드를 액세스 토큰으로 교환해 JWT를 발급합니다. "
                    + "앱 로그인과 달리 **가입은 시키지 않으며**, 가입되지 않은 계정이면 400을 반환합니다. "
                    + "`purpose`는 인가 페이지 주소를 받을 때와 같은 값이어야 합니다.")
    @PostMapping("/kakao/web")
    public ApiResponse<LoginResponse> kakaoWebLogin(@Valid @RequestBody KakaoWebLoginRequest request) {
        return ApiResponse.ok(authService.kakaoWebLogin(request.code(), request.purpose()));
    }

    @Operation(summary = "테스트 로그인 (개발용)",
            description = "카카오 없이 고정 테스트 계정으로 JWT를 발급합니다. 응답은 카카오 로그인과 동일합니다. ⚠️ 운영(공모전 제출) 전 제거 예정.")
    @PostMapping("/test-login")
    public ApiResponse<LoginResponse> testLogin() {
        return ApiResponse.ok(authService.testLogin());
    }
}
