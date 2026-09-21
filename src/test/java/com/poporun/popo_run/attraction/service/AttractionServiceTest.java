package com.poporun.popo_run.attraction.service;

import com.poporun.popo_run.attraction.dto.AttractionApiResponse.Item;
import com.poporun.popo_run.attraction.dto.AttractionDetailResponse;
import com.poporun.popo_run.attraction.dto.AttractionResponse;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.course.entity.CourseTrack;
import com.poporun.popo_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttractionServiceTest {

    @Mock
    private AttractionApiClient attractionApiClient;
    @Mock
    private CourseTrackRepository courseTrackRepository;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private AttractionService attractionService;

    // 출발(35.00,129.00) → 중간(35.05,129.00) → 종료(35.10,129.00) 로 남북으로 이어지는 구간.
    // 위도 0.05도 ≈ 5.6km라 중간 지점은 양끝에서 한참 떨어져 있다.
    private void stubTrack(String sectionId) {
        String trackJson = "[{\"lat\":35.00,\"lng\":129.00},{\"lat\":35.05,\"lng\":129.00},{\"lat\":35.10,\"lng\":129.00}]";
        CourseTrack track = CourseTrack.builder().section(sectionId).pointCount(3).trackJson(trackJson).build();
        when(courseTrackRepository.findById(sectionId)).thenReturn(Optional.of(track));
    }

    private Item item(String contentId, double lat, double lng) {
        return new Item(contentId, "테스트관광지", "부산 어딘가",
                String.valueOf(lng), String.valueOf(lat), null, null,
                null, null, null, null, null, null);
    }

    @Test
    void 전체_조회는_거리없이_그대로_반환한다() {
        when(attractionApiClient.busanAttractions())
                .thenReturn(List.of(item("1", 35.0, 129.0), item("2", 35.5, 129.5)));

        List<AttractionResponse> result = attractionService.getAll();

        assertEquals(2, result.size());
        assertNull(result.get(0).distanceM());
        assertEquals("테스트관광지", result.get(0).title());
    }

    // 관광지는 경로 중간에 있는 게 대부분이라, 출발/도착점이 아니라 경로 전체가 기준이어야 한다.
    @Test
    void 경로_중간에_있는_관광지도_반경에_걸린다() {
        stubTrack("2-2");
        // 경로 중간점(35.05,129.00) 바로 옆 — 출발·도착점에서는 5km 넘게 떨어져 있다
        when(attractionApiClient.busanAttractions()).thenReturn(List.of(item("1", 35.051, 129.0)));

        List<AttractionResponse> result = attractionService.getByCourse("2-2", 2000);

        assertEquals(1, result.size());
        assertTrue(result.get(0).distanceM() < 200);
    }

    @Test
    void 반경_밖_관광지는_제외된다() {
        stubTrack("2-2");
        // 경로에서 동쪽으로 0.1도(약 9km) 떨어진 지점
        when(attractionApiClient.busanAttractions()).thenReturn(List.of(item("1", 35.05, 129.1)));

        assertTrue(attractionService.getByCourse("2-2", 2000).isEmpty());
    }

    @Test
    void 경로에서_가까운_순으로_정렬한다() {
        stubTrack("2-2");
        when(attractionApiClient.busanAttractions()).thenReturn(List.of(
                item("먼곳", 35.06, 129.0),    // 경로에서 약 1.1km
                item("가까운곳", 35.0501, 129.0)));  // 경로에서 약 11m

        List<AttractionResponse> result = attractionService.getByCourse("2-2", 2000);

        assertEquals(List.of("가까운곳", "먼곳"), result.stream().map(AttractionResponse::contentId).toList());
        assertTrue(result.get(0).distanceM() < result.get(1).distanceM());
    }

    // 좌표가 없으면 거리를 못 구해 반경 판정 자체가 불가능하다 — 목록에서 뺀다
    @Test
    void 좌표가_없는_관광지는_코스_조회에서_제외된다() {
        stubTrack("2-2");
        when(attractionApiClient.busanAttractions())
                .thenReturn(List.of(new Item("1", "좌표없음", "부산", null, null, null, null,
                        null, null, null, null, null, null)));

        assertTrue(attractionService.getByCourse("2-2", 2000).isEmpty());
    }

    // 목록에 없는 정보(이용시간·주차·문의처)는 detailIntro2에서 온다
    @Test
    void 상세는_공통정보와_소개정보를_합쳐_반환한다() {
        Item common = new Item("129156", "가덕도 등대", "부산광역시 강서구 외양포로 10",
                "128.8295937487", "35.0006471157", "http://img/원본.jpg", "http://img/썸네일.jpg",
                "조선 말기에 건설된 유인등대", "<a href=\"http://home\">홈페이지</a>", null, null, null, null);
        Item intro = new Item("129156", null, null, null, null, null, null,
                null, null, "상시 개방", "연중무휴", "가능<br>요금 (무료)", "051-971-9710");
        when(attractionApiClient.detailCommon("129156")).thenReturn(common);
        when(attractionApiClient.detailIntro("129156")).thenReturn(intro);

        AttractionDetailResponse result = attractionService.getDetail("129156");

        assertEquals("가덕도 등대", result.title());
        assertEquals("조선 말기에 건설된 유인등대", result.overview());
        assertEquals("상시 개방", result.useTime());
        assertEquals("연중무휴", result.restDate());
        assertEquals("051-971-9710", result.infoCenter());
        assertEquals("http://img/원본.jpg", result.image());   // 원본 우선
    }

    // 소개정보가 없는 관광지도 있다 — 공통정보만으로 응답한다
    @Test
    void 소개정보가_없으면_해당_필드는_null이다() {
        Item common = new Item("1", "이름만있는곳", "부산", "129.0", "35.0", null, null,
                null, null, null, null, null, null);
        when(attractionApiClient.detailCommon("1")).thenReturn(common);
        when(attractionApiClient.detailIntro("1")).thenReturn(null);

        AttractionDetailResponse result = attractionService.getDetail("1");

        assertEquals("이름만있는곳", result.title());
        assertNull(result.useTime());
        assertNull(result.parking());
    }

    @Test
    void 없는_콘텐츠_상세는_NOT_FOUND_예외가_발생한다() {
        when(attractionApiClient.detailCommon("999")).thenReturn(null);

        BusinessException e = assertThrows(BusinessException.class,
                () -> attractionService.getDetail("999"));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 없는_구간이면_NOT_FOUND_예외가_발생한다() {
        when(courseTrackRepository.findById("9-9")).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> attractionService.getByCourse("9-9", 2000));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }
}
