package com.poporun.popo_run.courseguide.service;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.courseguide.dto.CourseGuideDetailResponse;
import com.poporun.popo_run.courseguide.dto.CourseGuideSummaryResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CourseGuideServiceTest {

    private final CourseGuideService service = new CourseGuideService("testbucket", "ap-northeast-2");

    @Test
    void 목록은_1부터_9코스까지_순서대로_반환한다() {
        List<CourseGuideSummaryResponse> list = service.getList();

        assertEquals(9, list.size());
        for (int i = 0; i < 9; i++) {
            assertEquals(i + 1, list.get(i).courseNo());
        }
        assertEquals("갈맷길 1코스", list.get(0).name());
        assertEquals("https://testbucket.s3.ap-northeast-2.amazonaws.com/course-guide/course-01.jpg", list.get(0).imageUrl());
        assertEquals("https://testbucket.s3.ap-northeast-2.amazonaws.com/course-guide/course-09.jpg", list.get(8).imageUrl());
    }

    @Test
    void 상세는_소개_문구와_설명까지_담아_반환한다() {
        CourseGuideDetailResponse c1 = service.getDetail(1);

        assertEquals(1, c1.courseNo());
        assertEquals("임랑 → 송정", c1.route());
        assertEquals(27.5, c1.distanceKm());
        assertEquals(9, c1.durationHours());
        assertEquals("해안길", c1.terrain());
        assertEquals("동해에서 시작하는 첫 러닝", c1.catchphrase());
        assertTrue(c1.description().startsWith("임랑부터 송정까지"));
    }

    @Test
    void 코스_번호가_1에서_9_밖이면_NOT_FOUND() {
        assertEquals(ErrorCode.NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.getDetail(0)).getErrorCode());
        assertEquals(ErrorCode.NOT_FOUND,
                assertThrows(BusinessException.class, () -> service.getDetail(10)).getErrorCode());
    }
}
