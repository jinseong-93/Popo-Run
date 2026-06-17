package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private GalmaetgilApiClient galmaetgilApiClient;
    @Mock
    private CourseTrackRepository courseTrackRepository;
    @Spy
    private TrackSimplifier trackSimplifier = new TrackSimplifier();
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private CourseService courseService;

    @Test
    void 코스정보와_솎은_경로를_합쳐서_반환한다() {
        // Item(kosNm, kosType, kosTxt, img, txt1, title, txt2)
        Item item = new Item("1코스", "1", "임랑해수욕장 ~ 송정해수욕장",
                "https://img/tour0101", "임랑 - (2.5km/50분) - 칠암", "1-1 구간", "하");
        when(galmaetgilApiClient.getCourses()).thenReturn(List.of(item));

        String trackJson = "[{\"lat\":35.1,\"lng\":129.1},{\"lat\":35.2,\"lng\":129.2}]";
        CourseTrack track = CourseTrack.builder().section("1-1").pointCount(2).trackJson(trackJson).build();
        when(courseTrackRepository.findAll()).thenReturn(List.of(track));

        List<CourseResponse> result = courseService.getCourses();

        assertEquals(1, result.size());
        CourseResponse course = result.get(0);
        assertEquals("1-1", course.sectionId());
        assertEquals("1코스", course.courseName());
        assertEquals("1-1 구간", course.sectionName());
        assertEquals("임랑해수욕장 ~ 송정해수욕장", course.route());
        assertEquals("하", course.difficulty());
        // target(200)보다 적으므로 좌표는 그대로 2개
        assertEquals(2, course.track().size());
        assertEquals(35.1, course.track().get(0).lat());
        assertEquals(129.1, course.track().get(0).lng());
    }

    @Test
    void 특정_구간을_조회한다() {
        Item item = new Item("1코스", "1", "임랑~송정", "img", "상세", "1-1 구간", "하");
        when(galmaetgilApiClient.getCourses()).thenReturn(List.of(item));
        CourseTrack track = CourseTrack.builder()
                .section("1-1").pointCount(1).trackJson("[{\"lat\":35.1,\"lng\":129.1}]").build();
        when(courseTrackRepository.findAll()).thenReturn(List.of(track));

        CourseResponse course = courseService.getCourse("1-1");

        assertEquals("1-1", course.sectionId());
        assertEquals("1코스", course.courseName());
    }

    @Test
    void 없는_구간_조회시_예외를_던진다() {
        Item item = new Item("1코스", "1", "임랑~송정", "img", "상세", "1-1 구간", "하");
        when(galmaetgilApiClient.getCourses()).thenReturn(List.of(item));
        when(courseTrackRepository.findAll()).thenReturn(List.of());

        assertThrows(BusinessException.class, () -> courseService.getCourse("9-9"));
    }
}
