package com.poporun.popo_run.config;

import com.poporun.popo_run.auth.jwt.JwtAuthenticationFilter;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.common.response.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // 브라우저 preflight(OPTIONS)가 인증에 막히지 않도록 시큐리티 체인에서 CORS 처리 (CorsConfig의 MVC 설정 사용)
                .cors(Customizer.withDefaults())
                // JWT 기반 stateless 인증이므로 세션/CSRF 사용 안 함
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/health", "/auth/**", "/courses", "/courses/**").permitAll()
                        .requestMatchers("/facilities", "/facilities/**").permitAll()
                        .requestMatchers("/pharmacies", "/pharmacies/**").permitAll()
                        .requestMatchers("/baths", "/baths/**").permitAll()
                        .requestMatchers("/wellness", "/wellness/**").permitAll()
                        .requestMatchers("/restaurants", "/restaurants/**").permitAll()
                        .requestMatchers("/attractions", "/attractions/**").permitAll()
                        .requestMatchers("/weather", "/weather/**").permitAll()
                        // 홈 화면 코스 카드(소개 콘텐츠) + 그 카드 이미지(정적 리소스)
                        .requestMatchers(HttpMethod.GET, "/course-guides", "/course-guides/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/notices", "/notices/**").permitAll()
                        // 카카오 푸시 발송 실패 콜백(return_url) — 카카오 서버가 호출하므로 인증 없이 공개
                        .requestMatchers(HttpMethod.POST, "/push/kakao/feedback").permitAll()
                        // 백오피스 — ADMIN 권한(JWT role 클레임)만 접근
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        // 프론트용 정적 API 명세 페이지 (static/docs/index.html)
                        .requestMatchers("/docs", "/docs/**").permitAll()
                        // 백오피스 화면(정적 HTML)은 공개 — 브라우저 주소창 접근이라 토큰을 붙일 수 없다.
                        // 실제 데이터는 페이지 안의 JS가 ADMIN 토큰으로 /admin/**을 호출해야 읽힌다.
                        .requestMatchers("/backoffice", "/backoffice/**").permitAll()
                        // 공지·이벤트 본문 뷰 페이지(정적 HTML). 앱이 WebView로 열며, 안의 JS가 공개 API를 호출한다.
                        .requestMatchers("/notice", "/notice/**").permitAll()
                        // 회원 탈퇴 페이지(정적 HTML). 앱 설치 없이 접근 가능해야 한다는 스토어 요건이라 공개다.
                        // 실제 삭제는 페이지 안의 JS가 카카오 로그인으로 받은 토큰으로 DELETE /users/me를 호출해야 일어난다.
                        .requestMatchers("/withdraw", "/withdraw/**").permitAll()
                        // 약관·개인정보 처리방침(정적 HTML). 로그인 없이 열람 — 스토어 심사·앱 동의화면 링크용.
                        .requestMatchers(HttpMethod.GET, "/legal", "/legal/**").permitAll()
                        // 고객지원 페이지(정적 HTML). App Store Support URL이라 로그인 없이 열람.
                        .requestMatchers(HttpMethod.GET, "/support", "/support/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                // 미인증(401)·권한부족(403)도 공통 응답 형식(ApiResponse)으로 반환
                .exceptionHandling(handler -> handler
                        .authenticationEntryPoint((request, response, e) ->
                                writeError(response, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((request, response, e) ->
                                writeError(response, ErrorCode.FORBIDDEN)));
        return http.build();
    }

    private void writeError(HttpServletResponse response, ErrorCode errorCode) throws IOException {
        response.setStatus(errorCode.getStatus());
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(
                ApiResponse.error(errorCode.getMessage())));
    }
}
