package com.poporun.popo_run.apilog.filter;

import com.poporun.popo_run.apilog.entity.ApiCallLog;
import com.poporun.popo_run.apilog.entity.ApiCallResult;
import com.poporun.popo_run.apilog.service.ApiCallLogService;
import com.poporun.popo_run.apilog.service.ApiEndpointCatalog;
import com.poporun.popo_run.apilog.service.TxIdGenerator;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ApiCallLogFilterTest {

    @Mock
    private ApiCallLogService apiCallLogService;
    @Mock
    private ApiEndpointCatalog apiEndpointCatalog;
    @Spy
    private TxIdGenerator txIdGenerator = new TxIdGenerator();

    @InjectMocks
    private ApiCallLogFilter filter;

    // ── 호출자 IP ────────────────────────────────────────────
    // Nginx 뒤라 getRemoteAddr()는 프록시 자신(127.0.0.1)이 된다. 헤더를 봐야 실제 호출자를 안다.

    @Test
    void X_Forwarded_For가_있으면_맨_앞_IP를_쓴다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/courses");
        request.addHeader("X-Forwarded-For", "203.0.113.7, 10.0.0.1, 10.0.0.2");
        request.addHeader("X-Real-IP", "10.0.0.1");
        request.setRemoteAddr("127.0.0.1");

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {});

        assertEquals("203.0.113.7", capturedLog().getClientIp());
    }

    // Nginx가 X-Forwarded-For를 안 붙이던 시기가 있어(2026-08까지) 폴백이 필요하다
    @Test
    void X_Forwarded_For가_없으면_X_Real_IP를_쓴다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/courses");
        request.addHeader("X-Real-IP", "203.0.113.9");
        request.setRemoteAddr("127.0.0.1");

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {});

        assertEquals("203.0.113.9", capturedLog().getClientIp());
    }

    @Test
    void 두_헤더가_모두_없으면_원격주소를_쓴다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/courses");
        request.setRemoteAddr("10.0.0.5");

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {});

        assertEquals("10.0.0.5", capturedLog().getClientIp());
    }

    @Test
    void 일반_요청을_캡처해_저장하고_응답은_그대로_전달한다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/courses");
        request.setQueryString("section=1-1");
        request.setRemoteAddr("10.0.0.5");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            ((HttpServletResponse) res).setStatus(200);
            res.getWriter().write("{\"ok\":true}");
        };

        filter.doFilter(request, response, chain);

        ApiCallLog log = capturedLog();
        assertEquals("GET /courses", log.getApiPath());
        assertEquals(200, log.getStatusCode());
        assertEquals("10.0.0.5", log.getClientIp());
        assertTrue(log.getRequestParam().contains("section=1-1"));
        assertEquals("{\"ok\":true}", log.getResponseBody());
        assertTrue(log.getTxId().matches("\\d{14}-\\d{4}"));
        // 응답 본문이 실제 클라이언트로 전달되어야 함
        assertEquals("{\"ok\":true}", response.getContentAsString());
    }

    @Test
    void X_Forwarded_For_헤더가_있으면_원래_IP를_기록한다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/courses");
        request.addHeader("X-Forwarded-For", "203.0.113.7, 10.0.0.1");
        request.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(200));

        assertEquals("203.0.113.7", capturedLog().getClientIp());
    }

    @Test
    void 제외_경로는_저장하지_않는다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/swagger-ui/index.html");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(200));

        verify(apiCallLogService, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void 인증_경로_요청_본문도_그대로_저장한다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/auth/login");
        request.setContent("{\"code\":\"super-secret-token\"}".getBytes(StandardCharsets.UTF_8));
        request.setContentType("application/json");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> {
            req.getInputStream().readAllBytes();  // 컨트롤러가 본문을 읽는 상황을 흉내 (캐시 채움)
            ((HttpServletResponse) res).setStatus(200);
        });

        assertEquals("{\"code\":\"super-secret-token\"}", capturedLog().getRequestParam());
    }

    @Test
    void 긴_응답은_잘라서_저장한다() throws Exception {
        String longBody = "x".repeat(5000);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/courses");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            ((HttpServletResponse) res).setStatus(200);
            res.getWriter().write(longBody);
        };

        filter.doFilter(request, response, chain);

        String stored = capturedLog().getResponseBody();
        assertTrue(stored.endsWith("...(truncated)"));
        assertEquals(4000 + "...(truncated)".length(), stored.length());
    }

    // ── 엔드포인트 설명 / 성공·실패 / 호출자 ──────────────────────

    @Test
    void 매칭된_패턴으로_엔드포인트_한글설명을_채운다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/runs/42");
        request.setAttribute(org.springframework.web.servlet.HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE,
                "/runs/{runId}");
        org.mockito.Mockito.when(apiEndpointCatalog.describe("GET", "/runs/{runId}"))
                .thenReturn("러닝 기록 상세 조회");

        filter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> ((HttpServletResponse) res).setStatus(200));

        ApiCallLog log = capturedLog();
        assertEquals("러닝 기록 상세 조회", log.getEndpointDescription());
        assertEquals(ApiCallResult.SUCCESS, log.getResult());
    }

    @Test
    void 상태코드가_400_이상이면_result가_FAIL이다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/runs");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> ((HttpServletResponse) res).setStatus(400));

        assertEquals(ApiCallResult.FAIL, capturedLog().getResult());
    }

    @Test
    void JwtFilter가_심은_userId를_호출자로_기록한다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/runs");
        request.setAttribute(ApiCallLogFilter.CALLER_ID_ATTRIBUTE, 7L);

        filter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> ((HttpServletResponse) res).setStatus(200));

        assertEquals(7L, capturedLog().getCallerId());
    }

    @Test
    void 인증되지_않은_호출은_callerId가_null이다() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/courses");

        filter.doFilter(request, new MockHttpServletResponse(),
                (req, res) -> ((HttpServletResponse) res).setStatus(200));

        assertEquals(null, capturedLog().getCallerId());
    }

    private ApiCallLog capturedLog() {
        ArgumentCaptor<ApiCallLog> captor = ArgumentCaptor.forClass(ApiCallLog.class);
        verify(apiCallLogService).save(captor.capture());
        return captor.getValue();
    }
}
