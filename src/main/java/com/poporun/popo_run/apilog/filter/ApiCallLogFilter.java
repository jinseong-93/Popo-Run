package com.poporun.popo_run.apilog.filter;

import com.poporun.popo_run.apilog.entity.ApiCallLog;
import com.poporun.popo_run.apilog.entity.ApiCallResult;
import com.poporun.popo_run.apilog.service.ApiCallLogService;
import com.poporun.popo_run.apilog.service.ApiEndpointCatalog;
import com.poporun.popo_run.apilog.service.TxIdGenerator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

// 모든 요청의 호출 이력을 캡처해 DB에 비동기 저장 (Security보다 바깥에서 동작하도록 최우선 순서)
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class ApiCallLogFilter extends OncePerRequestFilter {

    // 응답 본문 저장 길이 제한 (gpx 좌표 등 대용량 응답 대비)
    private static final int RESPONSE_LIMIT = 4000;
    // 요청 본문 캐싱 상한 (일반 JSON 요청은 전부 저장, 비정상 대용량만 방어)
    private static final int REQUEST_CACHE_LIMIT = 1024 * 1024;
    // 로깅 제외 경로 (헬스/스웨거/문서/정적 이미지 — API 호출이 아니거나 응답이 바이너리)
    private static final List<String> EXCLUDED = List.of(
            "/actuator", "/health", "/swagger-ui", "/v3/api-docs", "/favicon.ico", "/images/");
    // 요청 본문에 민감정보(카카오 액세스 토큰 등)가 담기는 경로 → 본문 마스킹
    private static final List<String> SENSITIVE = List.of("/auth");

    // JwtAuthenticationFilter가 인증 성공 시 심어두는 호출자 userId (요청 속성)
    public static final String CALLER_ID_ATTRIBUTE = "apilog.callerId";

    private final ApiCallLogService apiCallLogService;
    private final TxIdGenerator txIdGenerator;
    private final ApiEndpointCatalog apiEndpointCatalog;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (isExcluded(request.getRequestURI())) {
            filterChain.doFilter(request, response);
            return;
        }

        ContentCachingRequestWrapper req = new ContentCachingRequestWrapper(request, REQUEST_CACHE_LIMIT);
        ContentCachingResponseWrapper res = new ContentCachingResponseWrapper(response);
        LocalDateTime requestTime = LocalDateTime.now();
        try {
            filterChain.doFilter(req, res);
        } finally {
            try {
                saveLog(req, res, requestTime);
            } catch (Exception e) {
                // 로깅 준비 중 오류가 실제 응답에 영향 주지 않도록 격리
                log.warn("API 호출 이력 캡처 실패: {}", e.getMessage());
            }
            // 캐싱된 응답 본문을 실제 클라이언트로 반드시 내보냄
            res.copyBodyToResponse();
        }
    }

    private void saveLog(ContentCachingRequestWrapper req, ContentCachingResponseWrapper res,
                         LocalDateTime requestTime) {
        apiCallLogService.save(ApiCallLog.builder()
                .txId(txIdGenerator.next())
                .clientIp(clientIp(req))
                .apiPath(req.getMethod() + " " + req.getRequestURI())
                .endpointDescription(apiEndpointCatalog.describe(req.getMethod(), matchedPattern(req)))
                .requestParam(requestParam(req))
                .responseBody(truncate(new String(res.getContentAsByteArray(), StandardCharsets.UTF_8)))
                .statusCode(res.getStatus())
                .result(ApiCallResult.of(res.getStatus()))
                .callerId(callerId(req))
                .requestTime(requestTime)
                .responseTime(LocalDateTime.now())
                .build());
    }

    // DispatcherServlet이 매칭한 핸들러 경로 패턴("/runs/{runId}"). 핸들러에 닿지 못한 요청(404·인증 실패)은 null.
    private String matchedPattern(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return pattern != null ? pattern.toString() : null;
    }

    // JwtAuthenticationFilter가 인증에 성공했을 때만 채워져 있다
    private Long callerId(HttpServletRequest request) {
        Object callerId = request.getAttribute(CALLER_ID_ATTRIBUTE);
        return callerId instanceof Long ? (Long) callerId : null;
    }

    /**
     * 실제 호출자 IP. Nginx 리버스 프록시 뒤라 {@code getRemoteAddr()}는 프록시 자신(127.0.0.1)이 된다.
     *
     * <p>표준인 {@code X-Forwarded-For}를 먼저 보고, 없으면 {@code X-Real-IP}로 폴백한다 —
     * 2026-08까지 Nginx가 {@code X-Real-IP}만 붙이고 있어 <b>모든 로그의 IP가 127.0.0.1로 기록됐다.</b>
     * Nginx 설정을 고쳤지만, 설정이 다시 빠져도 IP를 잃지 않도록 두 헤더를 모두 본다.
     */
    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            // 프록시를 여러 번 거치면 "실제IP, 프록시1, 프록시2" 형태라 맨 앞이 원 호출자다
            return forwarded.split(",")[0].trim();
        }
        String realIp = request.getHeader("X-Real-IP");
        if (StringUtils.hasText(realIp)) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    // 쿼리스트링 + 본문. 민감 경로는 마스킹.
    private String requestParam(ContentCachingRequestWrapper request) {
        if (isSensitive(request.getRequestURI())) {
            return "***masked***";
        }
        StringBuilder sb = new StringBuilder();
        if (StringUtils.hasText(request.getQueryString())) {
            sb.append("?").append(request.getQueryString());
        }
        String body = new String(request.getContentAsByteArray(), StandardCharsets.UTF_8);
        if (StringUtils.hasText(body)) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(body);
        }
        return sb.toString();
    }

    private String truncate(String body) {
        if (body.length() <= RESPONSE_LIMIT) {
            return body;
        }
        return body.substring(0, RESPONSE_LIMIT) + "...(truncated)";
    }

    private boolean isExcluded(String uri) {
        return EXCLUDED.stream().anyMatch(uri::startsWith);
    }

    private boolean isSensitive(String uri) {
        return SENSITIVE.stream().anyMatch(uri::startsWith);
    }
}
