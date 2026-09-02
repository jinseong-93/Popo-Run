package com.poporun.popo_run.user.controller;

import com.poporun.popo_run.apilog.filter.ApiCallLogFilter;
import com.poporun.popo_run.auth.jwt.JwtAuthenticationFilter;
import com.poporun.popo_run.auth.jwt.JwtProvider;
import com.poporun.popo_run.config.SecurityConfig;
import com.poporun.popo_run.user.dto.UserMeResponse;
import com.poporun.popo_run.user.dto.UserUpdateRequest;
import com.poporun.popo_run.user.dto.UserWithdrawRequest;
import com.poporun.popo_run.user.entity.UserRole;
import com.poporun.popo_run.user.service.UserService;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 웹 계층(컨트롤러 + 시큐리티 필터 + 예외 핸들러)만 띄운다. DB/JPA는 로드하지 않으므로
// UserService는 목으로 대체 — 인증(401)·검증(400)·응답 포맷 검증에 실제 DB가 필요 없다.
@WebMvcTest(controllers = UserController.class,
        // API 호출 로깅 필터는 @Service 의존이 있고 이 테스트와 무관하므로 슬라이스에서 제외
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = ApiCallLogFilter.class))
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtProvider.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtProvider jwtProvider;
    @MockitoBean
    private UserService userService;

    @Test
    void 토큰_없이_보호된_API_호출시_401() throws Exception {
        mockMvc.perform(get("/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void 잘못된_토큰으로_호출시_401() throws Exception {
        mockMvc.perform(get("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer garbage-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void 유효한_토큰으로_내_정보를_조회한다() throws Exception {
        long userId = 1L;
        String token = jwtProvider.createToken(userId, UserRole.USER);
        when(userService.getMe(userId))
                .thenReturn(new UserMeResponse(userId, "테스트러너", null, null, null, false, false, true));

        mockMvc.perform(get("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.userId").value(userId))
                .andExpect(jsonPath("$.data.nickname").value("테스트러너"));
    }

    @Test
    void 내_정보를_수정하면_보낸_필드만_갱신된다() throws Exception {
        long userId = 1L;
        String token = jwtProvider.createToken(userId, UserRole.USER);
        when(userService.updateMe(eq(userId), any(UserUpdateRequest.class)))
                .thenReturn(new UserMeResponse(userId, "포포러너", "홍길동", "kakao@example.com", null, false, false, true));

        mockMvc.perform(patch("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"홍길동\", \"nickname\": \"포포러너\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("홍길동"))
                .andExpect(jsonPath("$.data.nickname").value("포포러너"))
                .andExpect(jsonPath("$.data.email").value("kakao@example.com"));
    }

    @Test
    void 이메일_형식이_잘못되면_400() throws Exception {
        long userId = 1L;
        String token = jwtProvider.createToken(userId, UserRole.USER);

        mockMvc.perform(patch("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
        // 검증 실패는 컨트롤러 바인딩 단계라 서비스까지 도달하지 않는다
        verify(userService, never()).updateMe(any(), any());
    }

    @Test
    void 회원_탈퇴를_호출하면_서비스를_호출하고_성공을_반환한다() throws Exception {
        long userId = 1L;
        String token = jwtProvider.createToken(userId, UserRole.USER);

        mockMvc.perform(delete("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"NOT_USING_OFTEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
        verify(userService).deleteMe(eq(userId), any(UserWithdrawRequest.class));
    }

    @Test
    void 토큰_없이_회원_탈퇴를_호출하면_401() throws Exception {
        mockMvc.perform(delete("/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"NOT_USING_OFTEN\"}"))
                .andExpect(status().isUnauthorized());
        verify(userService, never()).deleteMe(any(), any());
    }

    // 사유는 필수 — 빠지면 계정이 지워지기 전에 400으로 막힌다
    @Test
    void 탈퇴_사유가_없으면_400이고_삭제하지_않는다() throws Exception {
        String token = jwtProvider.createToken(1L, UserRole.USER);

        mockMvc.perform(delete("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("탈퇴 사유는 필수입니다."));
        verify(userService, never()).deleteMe(any(), any());
    }

    @Test
    void 직접_입력이_100자를_넘으면_400이다() throws Exception {
        String token = jwtProvider.createToken(1L, UserRole.USER);
        String tooLong = "가".repeat(101);

        mockMvc.perform(delete("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"OTHER\",\"detail\":\"" + tooLong + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("직접 입력은 100자 이하여야 합니다."));
        verify(userService, never()).deleteMe(any(), any());
    }

    // 한글 100자는 통과해야 한다 — 제한은 바이트가 아니라 글자 수 기준
    @Test
    void 한글_100자_직접_입력은_통과한다() throws Exception {
        String token = jwtProvider.createToken(1L, UserRole.USER);
        String exactly100 = "가".repeat(100);

        mockMvc.perform(delete("/users/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"OTHER\",\"detail\":\"" + exactly100 + "\"}"))
                .andExpect(status().isOk());
        verify(userService).deleteMe(eq(1L), any(UserWithdrawRequest.class));
    }
}
