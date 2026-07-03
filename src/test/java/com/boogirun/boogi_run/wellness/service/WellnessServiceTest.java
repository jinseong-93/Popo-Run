package com.boogirun.boogi_run.wellness.service;

import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.boogirun.boogi_run.wellness.dto.WellnessApiResponse.Item;
import com.boogirun.boogi_run.wellness.dto.WellnessResponse;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WellnessServiceTest {

    @Mock
    private WellnessApiClient wellnessApiClient;
    @Mock
    private CourseTrackRepository courseTrackRepository;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private WellnessService wellnessService;

    // 출발(35.0,129.0)과 종료(36.0,130.0)가 멀리 떨어진 구간
    private void stubTrack(String sectionId) {
        String trackJson = "[{\"lat\":35.0,\"lng\":129.0},{\"lat\":36.0,\"lng\":130.0}]";
        CourseTrack track = CourseTrack.builder().section(sectionId).pointCount(2).trackJson(trackJson).build();
        when(courseTrackRepository.findById(sectionId)).thenReturn(Optional.of(track));
    }

    private Item item(String contentId, double lat, double lng) {
        return new Item(contentId, "58", "테스트스팟", "부산 어딘가", null,
                String.valueOf(lng), String.valueOf(lat), null, null, null,
                null, null, null, "EX050100", null, null, null, null);
    }

    @Test
    void 출발_종료_양쪽_조회결과를_병합하고_중복을_제거한다() {
        stubTrack("2-2");
        // 출발점 조회 결과와 종료점 조회 결과에 같은 항목(id=1)이 겹침
        when(wellnessApiClient.locationBased(35.0, 129.0, 5000))
                .thenReturn(List.of(item("1", 35.0, 129.0)));
        when(wellnessApiClient.locationBased(36.0, 130.0, 5000))
                .thenReturn(List.of(item("1", 35.0, 129.0), item("2", 36.0, 130.0)));

        List<WellnessResponse> result = wellnessService.getByCourse("2-2", 5000);

        assertEquals(2, result.size());
        verify(wellnessApiClient).locationBased(35.0, 129.0, 5000);
        verify(wellnessApiClient).locationBased(36.0, 130.0, 5000);
    }

    @Test
    void 출발_종료_중_더_가까운_거리로_정렬한다() {
        stubTrack("2-2");
        // 종료점 바로 옆(id=near-end) vs 출발점에 정확히 위치(id=at-start)
        when(wellnessApiClient.locationBased(35.0, 129.0, 5000))
                .thenReturn(List.of(item("at-start", 35.0, 129.0)));
        when(wellnessApiClient.locationBased(36.0, 130.0, 5000))
                .thenReturn(List.of(item("near-end", 35.995, 129.995)));

        List<WellnessResponse> result = wellnessService.getByCourse("2-2", 5000);

        assertEquals(2, result.size());
        assertEquals("at-start", result.get(0).contentId());
        assertEquals(0, result.get(0).distanceM());
        assertTrue(result.get(0).distanceM() < result.get(1).distanceM());
    }

    @Test
    void 양쪽_반경_내_결과가_없으면_부산_전역으로_폴백한다() {
        stubTrack("2-2");
        when(wellnessApiClient.locationBased(35.0, 129.0, 5000)).thenReturn(List.of());
        when(wellnessApiClient.locationBased(36.0, 130.0, 5000)).thenReturn(List.of());
        when(wellnessApiClient.busanAll()).thenReturn(List.of(item("busan-1", 35.5, 129.5)));

        List<WellnessResponse> result = wellnessService.getByCourse("2-2", 5000);

        assertEquals(1, result.size());
        assertEquals("busan-1", result.get(0).contentId());
        verify(wellnessApiClient).busanAll();
    }
}
