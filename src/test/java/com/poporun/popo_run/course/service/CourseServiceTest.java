package com.poporun.popo_run.course.service;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.course.dto.CourseDetailResponse;
import com.poporun.popo_run.course.dto.CourseTrackResponse;
import com.poporun.popo_run.course.dto.GalmaetgilApiResponse.Item;
import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.course.entity.CourseTrack;
import com.poporun.popo_run.course.repository.CourseRepository;
import com.poporun.popo_run.course.repository.CourseTrackRepository;
import com.poporun.popo_run.favorite.entity.CourseFavorite;
import com.poporun.popo_run.favorite.repository.CourseFavoriteRepository;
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
import static org.mockito.Mockito.never;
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
    @Mock
    private CourseFavoriteRepository courseFavoriteRepository;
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
    void 코스_목록은_최소정보와_전체좌표를_반환한다() {
        when(courseRepository.findByEnabledTrue()).thenReturn(List.of(course("1-1")));

        String trackJson = "[{\"lat\":35.1,\"lng\":129.1},{\"lat\":35.2,\"lng\":129.2}]";
        CourseTrack track = CourseTrack.builder().section("1-1").pointCount(2).trackJson(trackJson).build();
        when(courseTrackRepository.findAll()).thenReturn(List.of(track));

        List<CourseTrackResponse> result = courseService.getCourses(null);

        assertEquals(1, result.size());
        CourseTrackResponse c = result.get(0);
        assertEquals("1-1", c.sectionId());
        assertEquals("1코스", c.courseName());
        assertEquals("1-1 구간", c.sectionName());
        assertEquals("하", c.difficulty());
        // 비로그인 호출은 즐겨찾기 전부 false
        assertEquals(false, c.favorite());
        // 원본 좌표를 솎지 않고 그대로 반환
        assertEquals(2, c.track().size());
        assertEquals(35.1, c.track().get(0).lat());
        assertEquals(129.1, c.track().get(0).lng());
    }

    @Test
    void 로그인_사용자는_즐겨찾기한_구간이_표시된다() {
        when(courseRepository.findByEnabledTrue()).thenReturn(List.of(course("1-1"), course("1-2")));
        when(courseTrackRepository.findAll()).thenReturn(List.of());
        when(courseFavoriteRepository.findByUserIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(CourseFavorite.builder().userId(1L).sectionId("1-2").build()));

        List<CourseTrackResponse> result = courseService.getCourses(1L);

        assertEquals(false, result.get(0).favorite());  // 1-1
        assertEquals(true, result.get(1).favorite());   // 1-2
    }

    @Test
    void 특정_구간은_좌표없이_상세정보를_반환한다() {
        when(courseRepository.findById("1-1")).thenReturn(Optional.of(course("1-1")));

        CourseDetailResponse course = courseService.getCourse("1-1");

        assertEquals("1-1", course.sectionId());
        assertEquals("1코스", course.courseName());
        assertEquals("임랑해수욕장 ~ 송정해수욕장", course.route());
    }

    // 갈맷길 routeDetail의 거리·시간은 공공데이터 반올림값(그마저도 도보 기준)이고 테스트 코스(T-)에는
    // 아예 없어, 총 거리는 경로 좌표에서 계산하고 예상시간은 조깅 페이스 7분30초/km로 환산한다.
    @Test
    void 목록은_경로_좌표로_총거리를_계산한다() {
        when(courseRepository.findByEnabledTrue()).thenReturn(List.of(course("1-1")));
        // 위도 1도(자오선) = 약 111.19km
        String trackJson = "[{\"lat\":35.0,\"lng\":129.0},{\"lat\":36.0,\"lng\":129.0}]";
        when(courseTrackRepository.findAll()).thenReturn(List.of(
                CourseTrack.builder().section("1-1").pointCount(2).trackJson(trackJson).build()));

        List<CourseTrackResponse> result = courseService.getCourses(null);

        assertEquals(111.19, result.get(0).distanceKm());
        assertEquals(834, result.get(0).estimatedMinutes());  // 111.19km × 7.5분
    }

    @Test
    void 상세도_경로_좌표로_총거리를_계산한다() {
        when(courseRepository.findById("1-1")).thenReturn(Optional.of(course("1-1")));
        String trackJson = "[{\"lat\":35.0,\"lng\":129.0},{\"lat\":36.0,\"lng\":129.0}]";
        when(courseTrackRepository.findById("1-1")).thenReturn(Optional.of(
                CourseTrack.builder().section("1-1").pointCount(2).trackJson(trackJson).build()));

        CourseDetailResponse detail = courseService.getCourse("1-1");
        assertEquals(111.19, detail.distanceKm());
        assertEquals(834, detail.estimatedMinutes());
    }

    @Test
    void 좌표가_없는_구간의_총거리와_예상시간은_0이다() {
        when(courseRepository.findById("1-1")).thenReturn(Optional.of(course("1-1")));
        when(courseTrackRepository.findById("1-1")).thenReturn(Optional.empty());

        CourseDetailResponse detail = courseService.getCourse("1-1");
        assertEquals(0.0, detail.distanceKm());
        assertEquals(0, detail.estimatedMinutes());
    }

    @Test
    void 없는_구간_조회시_예외를_던진다() {
        when(courseRepository.findById("9-9")).thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> courseService.getCourse("9-9"));
    }

    // enabled=false는 지우지 않고 숨기는 용도(예: 실기기 테스트 코스). 목록·상세 둘 다 없는 것처럼 취급한다.
    @Test
    void 목록_조회는_비활성_코스를_요청하지_않는다() {
        when(courseRepository.findByEnabledTrue()).thenReturn(List.of());
        when(courseTrackRepository.findAll()).thenReturn(List.of());

        courseService.getCourses(null);

        verify(courseRepository, never()).findAll();
    }

    @Test
    void 비활성_코스_상세_조회는_404다() {
        Course disabled = Course.builder().sectionId("T-1").enabled(false).build();
        when(courseRepository.findById("T-1")).thenReturn(Optional.of(disabled));

        assertThrows(BusinessException.class, () -> courseService.getCourse("T-1"));
    }

    @Test
    void 코스를_외부API에서_받아_DB를_갱신한다() {
        // Item(kosNm, kosType, kosTxt, img, txt1, title, txt2)
        Item item = new Item("1코스", "1", "임랑~송정", "img", "상세", "1-1 구간", "하");
        when(galmaetgilApiClient.getCourses()).thenReturn(List.of(item));

        courseService.refreshCourses();

        verify(courseRepository).deleteBySectionIdNotLike("T-%");
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Course>> captor = ArgumentCaptor.forClass(List.class);
        verify(courseRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("1-1", captor.getValue().get(0).getSectionId());
    }

    // 실기기 테스트용 코스(T-)는 갈맷길 API 응답에 없어, 통째로 지우면 일일 배치마다 사라진다.
    @Test
    void 갱신할_때_테스트_코스는_지우지_않는다() {
        Item item = new Item("1코스", "1", "임랑~송정", "img", "상세", "1-1 구간", "하");
        when(galmaetgilApiClient.getCourses()).thenReturn(List.of(item));

        courseService.refreshCourses();

        verify(courseRepository, never()).deleteAllInBatch();
        verify(courseRepository).deleteBySectionIdNotLike("T-%");
    }
}
