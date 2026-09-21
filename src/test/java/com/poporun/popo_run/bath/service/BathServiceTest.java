package com.poporun.popo_run.bath.service;

import com.poporun.popo_run.bath.dto.BathApiResponse.Item;
import com.poporun.popo_run.bath.dto.BathResponse;
import com.poporun.popo_run.bath.entity.Bath;
import com.poporun.popo_run.bath.repository.BathRepository;
import com.poporun.popo_run.course.service.CourseSectionMatcher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BathServiceTest {

    @Mock
    private BathApiClient bathApiClient;
    @Mock
    private BathRepository bathRepository;
    @Mock
    private CourseSectionMatcher courseSectionMatcher;

    @InjectMocks
    private BathService bathService;

    // 실제 부산 좌표 (TmConverterTest에서 검증한 값 중 하나)
    private static final String TM_X = "388530.850846582";
    private static final String TM_Y = "189027.110145265";

    private Item item(String name, String tmX, String tmY, String sweatRoom) {
        return new Item("MNG-1", name, "부산광역시 해운대구 어딘가로 1", "부산광역시 해운대구 우동 1",
                "051-000-0000", "공동탕업", sweatRoom, "01", tmX, tmY);
    }

    private Bath bath(String name) {
        return Bath.from(item(name, TM_X, TM_Y, "Y"));
    }

    @Test
    void 구간별_목욕장을_조회한다() {
        when(bathRepository.findBySectionId("2-2"))
                .thenReturn(List.of(bath("해운대사우나"), bath("동백찜질방")));

        List<BathResponse> result = bathService.getByCourse("2-2");

        assertEquals(2, result.size());
        assertEquals("해운대사우나", result.get(0).name());
        assertTrue(result.get(0).sweatRoom());
    }

    // 적재 시점에 TM → WGS84로 바꿔 저장한다 (조회할 때마다 변환하지 않도록)
    @Test
    void 적재하면_TM좌표가_WGS84로_변환된다() {
        when(bathApiClient.getBaths()).thenReturn(List.of(item("해운대사우나", TM_X, TM_Y, "Y")));
        when(courseSectionMatcher.loadSectionTracks()).thenReturn(List.of());
        when(courseSectionMatcher.matchingSections(any(), anyDouble(), anyDouble())).thenReturn(Set.of("2-1"));

        bathService.refreshBaths();

        ArgumentCaptor<List<Bath>> captor = ArgumentCaptor.forClass(List.class);
        verify(bathRepository).saveAll(captor.capture());
        Bath saved = captor.getValue().get(0);
        assertEquals(35.1828, saved.getLat(), 0.001);
        assertEquals(129.0705, saved.getLng(), 0.001);
        assertEquals(Set.of("2-1"), saved.getSectionIds());
    }

    @Test
    void 찜질시설_여부를_Y_N으로_읽는다() {
        assertTrue(Bath.from(item("A", TM_X, TM_Y, "Y")).isSweatRoom());
        assertFalse(Bath.from(item("B", TM_X, TM_Y, "N")).isSweatRoom());
        assertFalse(Bath.from(item("C", TM_X, TM_Y, null)).isSweatRoom());
    }

    // 지도 핀 용도라 좌표 없는 업소는 적재하지 않는다 (약국과 같은 기준)
    @Test
    void 좌표가_없거나_부산_밖이면_적재하지_않는다() {
        when(bathApiClient.getBaths()).thenReturn(List.of(
                item("정상", TM_X, TM_Y, "Y"),
                item("좌표없음", "", "", "N"),
                item("서울", "198000.0", "551000.0", "N")));   // 서울 TM
        when(courseSectionMatcher.loadSectionTracks()).thenReturn(List.of());
        when(courseSectionMatcher.matchingSections(any(), anyDouble(), anyDouble())).thenReturn(Set.of());

        bathService.refreshBaths();

        ArgumentCaptor<List<Bath>> captor = ArgumentCaptor.forClass(List.class);
        verify(bathRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("정상", captor.getValue().get(0).getName());
    }

    @Test
    void 응답이_비면_기존_데이터를_유지한다() {
        when(bathApiClient.getBaths()).thenReturn(List.of());

        bathService.refreshBaths();

        verify(bathRepository, never()).deleteAll();
        verify(bathRepository, never()).saveAll(any());
    }
}
