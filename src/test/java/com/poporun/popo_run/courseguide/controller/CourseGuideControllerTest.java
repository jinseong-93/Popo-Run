package com.poporun.popo_run.courseguide.controller;

import com.poporun.popo_run.apilog.filter.ApiCallLogFilter;
import com.poporun.popo_run.auth.jwt.JwtAuthenticationFilter;
import com.poporun.popo_run.auth.jwt.JwtProvider;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.courseguide.dto.CourseGuideDetailResponse;
import com.poporun.popo_run.courseguide.dto.CourseGuideSummaryResponse;
import com.poporun.popo_run.courseguide.service.CourseGuideService;
import com.poporun.popo_run.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// 공개(인증 불필요) 접근을 실제 시큐리티 체인으로 검증. 데이터는 서비스 목으로 대체.
@WebMvcTest(controllers = CourseGuideController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE, classes = ApiCallLogFilter.class))
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtProvider.class})
class CourseGuideControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private CourseGuideService courseGuideService;

    @Test
    void 목록은_인증_없이_조회된다() throws Exception {
        when(courseGuideService.getList()).thenReturn(List.of(
                new CourseGuideSummaryResponse(1, "갈맷길 1코스", "임랑 → 송정", 27.5, 9, "해안길",
                        "https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-01.jpg")));

        mockMvc.perform(get("/course-guides"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].courseNo").value(1))
                .andExpect(jsonPath("$.data[0].name").value("갈맷길 1코스"));
    }

    @Test
    void 상세는_인증_없이_조회된다() throws Exception {
        when(courseGuideService.getDetail(3)).thenReturn(
                new CourseGuideDetailResponse(3, "갈맷길 3코스", "오륙도 → 영도", 42.0, 14, "도심길",
                        "산복도로와 흰여울, 부산의 시간", "신선대·UN기념공원...",
                        "https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-03.jpg"));

        mockMvc.perform(get("/course-guides/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.courseNo").value(3))
                .andExpect(jsonPath("$.data.catchphrase").value("산복도로와 흰여울, 부산의 시간"));
    }

    @Test
    void 범위_밖_코스_번호는_404() throws Exception {
        when(courseGuideService.getDetail(99)).thenThrow(new BusinessException(ErrorCode.NOT_FOUND));

        mockMvc.perform(get("/course-guides/99"))
                .andExpect(status().isNotFound());
    }
}
