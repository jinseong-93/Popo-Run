package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import com.boogirun.boogi_run.course.entity.Course;
import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseRepository;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseServiceTest {

    @Mock
    private GalmaetgilApiClient galmaetgilApiClient;
    @Mock
    private CourseRepository courseRepository;
    @Mock
    private CourseTrackRepository courseTrackRepository;
    @Spy
    private TrackSimplifier trackSimplifier = new TrackSimplifier();
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private CourseService courseService;

    private Course course(String sectionId) {
        return Course.builder()
                .sectionId(sectionId)
                .courseName("1코스")
                .sectionName(sectionId + " 구간")
                .route("임랑해수욕장 ~ 송정해수욕장")
                .difficulty("하")
                .build();
    }

    @Test
    void 코스정보와_솎은_경로를_합쳐서_반환한다() {
        when(courseRepository.findAll()).thenReturn(List.of(course("1-1")));

        String trackJson = "[{\"lat\":35.1,\"lng\":129.1},{\"lat\":35.2,\"lng\":129.2}]";
        CourseTrack track = CourseTrack.builder().section("1-1").pointCount(2).trackJson(trackJson).build();
        when(courseTrackRepository.findAll()).thenReturn(List.of(track));

        List<CourseResponse> result = courseService.getCourses();

        assertEquals(1, result.size());
        CourseResponse c = result.get(0);
        assertEquals("1-1", c.sectionId());
        assertEquals("1코스", c.courseName());
        assertEquals("1-1 구간", c.sectionName());
        assertEquals("임랑해수욕장 ~ 송정해수욕장", c.route());
        assertEquals("하", c.difficulty());
        // target(200)보다 적으므로 좌표는 그대로 2개
        assertEquals(2, c.track().size());
        assertEquals(35.1, c.track().get(0).lat());
        assertEquals(129.1, c.track().get(0).lng());
    }

    @Test
    void 특정_구간을_조회한다() {
        when(courseRepository.findById("1-1")).thenReturn(Optional.of(course("1-1")));
        CourseTrack track = CourseTrack.builder()
                .section("1-1").pointCount(1).trackJson("[{\"lat\":35.1,\"lng\":129.1}]").build();
        when(courseTrackRepository.findById("1-1")).thenReturn(Optional.of(track));

        CourseResponse course = courseService.getCourse("1-1");

        assertEquals("1-1", course.sectionId());
        assertEquals("1코스", course.courseName());
    }

    @Test
    void 없는_구간_조회시_예외를_던진다() {
        when(courseRepository.findById("9-9")).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> courseService.getCourse("9-9"));
    }

    @Test
    void 코스를_외부API에서_받아_DB를_갱신한다() {
        // Item(kosNm, kosType, kosTxt, img, txt1, title, txt2)
        Item item = new Item("1코스", "1", "임랑~송정", "img", "상세", "1-1 구간", "하");
        when(galmaetgilApiClient.getCourses()).thenReturn(List.of(item));

        courseService.refreshCourses();

        verify(courseRepository).deleteAllInBatch();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Course>> captor = ArgumentCaptor.forClass(List.class);
        verify(courseRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("1-1", captor.getValue().get(0).getSectionId());
    }
}
