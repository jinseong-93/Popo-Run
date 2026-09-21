package com.poporun.popo_run.notification.push;

import com.poporun.popo_run.apilog.filter.ApiCallLogFilter;
import com.poporun.popo_run.auth.jwt.JwtAuthenticationFilter;
import com.poporun.popo_run.auth.jwt.JwtProvider;
import com.poporun.popo_run.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 카카오가 인증 없이 form-urlencoded로 POST하는 콜백. 시큐리티에서 공개(permitAll)돼야 한다.
@WebMvcTest(controllers = PushFeedbackController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = ApiCallLogFilter.class))
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtProvider.class})
class PushFeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private PushFeedbackService pushFeedbackService;

    @Test
    void 인증_없이_콜백을_받고_서비스로_넘긴다() throws Exception {
        mockMvc.perform(post("/push/kakao/feedback")
                        .param("userId", "26")
                        .param("pushToken", "dead-token"))
                .andExpect(status().isOk());

        verify(pushFeedbackService).handleFailure(eq(26L), eq("dead-token"), isNull());
    }

    @Test
    void newPushToken도_함께_넘긴다() throws Exception {
        mockMvc.perform(post("/push/kakao/feedback")
                        .param("userId", "26")
                        .param("pushToken", "old-token")
                        .param("newPushToken", "fresh-token")
                        .param("date", "1788400000000"))
                .andExpect(status().isOk());

        verify(pushFeedbackService).handleFailure(eq(26L), eq("old-token"), eq("fresh-token"));
    }
}
