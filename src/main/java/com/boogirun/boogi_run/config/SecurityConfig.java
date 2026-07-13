package com.boogirun.boogi_run.config;

import com.boogirun.boogi_run.auth.jwt.JwtAuthenticationFilter;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.common.response.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
                        .requestMatchers("/wellness", "/wellness/**").permitAll()
                        .requestMatchers("/restaurants", "/restaurants/**").permitAll()
                        .requestMatchers("/weather", "/weather/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        // 프론트용 정적 API 명세 페이지 (static/docs/index.html)
                        .requestMatchers("/docs", "/docs/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                // 미인증 요청도 공통 응답 형식(ApiResponse)으로 401 반환
                .exceptionHandling(handler -> handler.authenticationEntryPoint((request, response, e) -> {
                    response.setStatus(ErrorCode.UNAUTHORIZED.getStatus());
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write(objectMapper.writeValueAsString(
                            ApiResponse.error(ErrorCode.UNAUTHORIZED.getMessage())));
                }));
        return http.build();
    }
}
