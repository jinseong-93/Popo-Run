package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private GalmaetgilApiClient galmaetgilApiClient;

    @InjectMocks
    private CourseService courseService;

    @Test
    void 공공API_구간을_CourseResponse로_변환한다() {
        // Item(kosNm, kosType, kosTxt, img, txt1, title, txt2)
        Item item = new Item("1코스", "1", "임랑해수욕장 ~ 송정해수욕장",
                "https://img/tour0101", "임랑 - (2.5km/50분) - 칠암", "1-1 구간", "하");
        when(galmaetgilApiClient.getCourses()).thenReturn(List.of(item));

        List<CourseResponse> result = courseService.getCourses();

        assertEquals(1, result.size());
        CourseResponse course = result.get(0);
        assertEquals("1코스", course.courseName());
        assertEquals("1", course.courseType());
        assertEquals("1-1 구간", course.sectionName());
        assertEquals("임랑해수욕장 ~ 송정해수욕장", course.route());
        assertEquals("임랑 - (2.5km/50분) - 칠암", course.routeDetail());
        assertEquals("하", course.difficulty());
        assertEquals("https://img/tour0101", course.imageUrl());
    }
}
