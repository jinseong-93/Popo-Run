package com.poporun.popo_run.notice.controller;

import com.poporun.popo_run.apilog.filter.ApiCallLogFilter;
import com.poporun.popo_run.auth.jwt.JwtAuthenticationFilter;
import com.poporun.popo_run.auth.jwt.JwtProvider;
import com.poporun.popo_run.config.SecurityConfig;
import com.poporun.popo_run.notice.dto.NoticeCreateRequest;
import com.poporun.popo_run.notice.dto.NoticeResponse;
import com.poporun.popo_run.notice.entity.NoticeType;
import com.poporun.popo_run.notice.service.NoticeService;
import com.poporun.popo_run.user.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 백오피스 접근 제어(ADMIN 전용)를 실제 시큐리티 체인으로 검증한다. DB는 필요 없어 서비스는 목으로 대체.
@WebMvcTest(controllers = AdminNoticeController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = ApiCallLogFilter.class))
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtProvider.class})
class AdminNoticeControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtProvider jwtProvider;
    @MockitoBean
    private NoticeService noticeService;

    private static final String CREATE_BODY =
            "{\"type\": \"NOTICE\", \"title\": \"공지\", \"content\": \"본문\", \"published\": true}";

    private NoticeResponse response() {
        return new NoticeResponse(1L, NoticeType.NOTICE, "공지", "본문", null, null, null,
                true, LocalDateTime.now());
    }

    @Test
    void 관리자_토큰이면_공지를_등록할_수_있다() throws Exception {
        String token = jwtProvider.createToken(1L, UserRole.ADMIN);
        when(noticeService.create(any(NoticeCreateRequest.class))).thenReturn(response());

        mockMvc.perform(post("/admin/notices")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.noticeId").value(1));
    }

    @Test
    void 일반_유저_토큰이면_403이다() throws Exception {
        String token = jwtProvider.createToken(2L, UserRole.USER);

        mockMvc.perform(post("/admin/notices")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CREATE_BODY))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("권한이 없습니다."));
        verify(noticeService, never()).create(any());
    }

    @Test
    void 토큰이_없으면_401이다() throws Exception {
        mockMvc.perform(get("/admin/notices"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void 일반_유저는_삭제도_403이다() throws Exception {
        String token = jwtProvider.createToken(2L, UserRole.USER);

        mockMvc.perform(delete("/admin/notices/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden());
        verify(noticeService, never()).delete(any());
    }

    @Test
    void 관리자여도_제목이_없으면_400이다() throws Exception {
        String token = jwtProvider.createToken(1L, UserRole.ADMIN);

        mockMvc.perform(post("/admin/notices")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\": \"NOTICE\", \"content\": \"본문\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
        verify(noticeService, never()).create(any());
    }
}
