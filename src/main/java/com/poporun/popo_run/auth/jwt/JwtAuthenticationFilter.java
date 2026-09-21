package com.poporun.popo_run.auth.jwt;

import com.poporun.popo_run.apilog.filter.ApiCallLogFilter;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtProvider jwtProvider;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            try {
                Claims claims = jwtProvider.parseClaims(header.substring(BEARER_PREFIX.length()));
                Long userId = Long.valueOf(claims.getSubject());
                SecurityContextHolder.getContext().setAuthentication(
                        new UsernamePasswordAuthenticationToken(userId, null, authorities(claims)));
                // 호출 이력 필터가 요청 스레드 밖에서도 호출자를 알 수 있도록 남긴다
                request.setAttribute(ApiCallLogFilter.CALLER_ID_ATTRIBUTE, userId);
            } catch (JwtException | IllegalArgumentException e) {
                // 유효하지 않은 토큰 → 인증 미설정 상태로 통과, entry point에서 401 처리
            }
        }
        filterChain.doFilter(request, response);
    }

    // role 클레임을 시큐리티 권한으로 변환 (ROLE_ADMIN → hasRole("ADMIN"))
    private List<GrantedAuthority> authorities(Claims claims) {
        String role = claims.get(JwtProvider.ROLE_CLAIM, String.class);
        return role == null
                ? List.of()
                : List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }
}
