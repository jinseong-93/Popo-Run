package com.poporun.popo_run.pharmacy.service;

import com.poporun.popo_run.course.service.CourseSectionMatcher;
import com.poporun.popo_run.pharmacy.dto.PharmacyApiResponse.Item;
import com.poporun.popo_run.pharmacy.dto.PharmacyResponse;
import com.poporun.popo_run.pharmacy.entity.BusinessHour;
import com.poporun.popo_run.pharmacy.entity.Pharmacy;
import com.poporun.popo_run.pharmacy.repository.PharmacyRepository;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PharmacyServiceTest {

    @Mock
    private PharmacyApiClient pharmacyApiClient;
    @Mock
    private PharmacyRepository pharmacyRepository;
    @Mock
    private CourseSectionMatcher courseSectionMatcher;

    @InjectMocks
    private PharmacyService pharmacyService;

    // hpid, name, addr, tel, direction, lat, lng, 월~공휴일 시작/종료
    private Item item(String hpid, String name, String lat, String lng) {
        return new Item(hpid, name, "부산광역시 서구 까치고개로 216-1", "051-241-0123", "토성역 8번출구",
                lat, lng,
                "0900", "1800", "0900", "1800", "0900", "1800", "0900", "1800", "0900", "1800",
                "0900", "1300", null, null, null, null);
    }

    private Pharmacy pharmacy(String name) {
        return Pharmacy.from(item("C1", name, "35.0996", "129.0195"));
    }

    // ── 조회 ─────────────────────────────────────────────────

    @Test
    void 구간별_약국을_조회한다() {
        when(pharmacyRepository.findBySectionId("2-2"))
                .thenReturn(List.of(pharmacy("가나약국"), pharmacy("다라약국")));

        List<PharmacyResponse> result = pharmacyService.getByCourse("2-2");

        assertEquals(2, result.size());
        assertEquals("가나약국", result.get(0).name());
    }

    // 정보가 없는 요일은 키 자체를 빼서 "휴무"로 오해되지 않게 한다
    @Test
    void 영업시간은_정보가_있는_요일만_내려간다() {
        when(pharmacyRepository.findBySectionId("2-2")).thenReturn(List.of(pharmacy("가나약국")));

        PharmacyResponse response = pharmacyService.getByCourse("2-2").get(0);

        assertEquals("0900", response.businessHours().get("mon").start());
        assertEquals("1300", response.businessHours().get("sat").end());
        assertFalse(response.businessHours().containsKey("sun"));
        assertFalse(response.businessHours().containsKey("holiday"));
    }

    // ── 적재 ─────────────────────────────────────────────────

    @Test
    void 외부API에서_받아_DB를_갱신하고_구간을_매칭한다() {
        when(pharmacyApiClient.getPharmacies()).thenReturn(List.of(
                item("C1", "가나약국", "35.0996", "129.0195"),
                item("C2", "다라약국", "35.1587", "129.1604")));
        when(courseSectionMatcher.loadSectionTracks()).thenReturn(List.of());
        when(courseSectionMatcher.matchingSections(any(), anyDouble(), anyDouble()))
                .thenReturn(Set.of("2-2"));

        pharmacyService.refreshPharmacies();

        ArgumentCaptor<List<Pharmacy>> captor = ArgumentCaptor.forClass(List.class);
        verify(pharmacyRepository).deleteAll();
        verify(pharmacyRepository).saveAll(captor.capture());
        List<Pharmacy> saved = captor.getValue();
        assertEquals(2, saved.size());
        assertEquals(Set.of("2-2"), saved.get(0).getSectionIds());
    }

    // 지도에 핀을 찍는 용도라 좌표 없는 약국은 적재하지 않는다
    @Test
    void 좌표가_없는_약국은_적재하지_않는다() {
        when(pharmacyApiClient.getPharmacies()).thenReturn(List.of(
                item("C1", "가나약국", "35.0996", "129.0195"),
                item("C2", "좌표없음약국", "", ""),
                item("C3", "범위밖약국", "37.5665", "126.9780")));   // 서울 좌표
        when(courseSectionMatcher.loadSectionTracks()).thenReturn(List.of());
        when(courseSectionMatcher.matchingSections(any(), anyDouble(), anyDouble()))
                .thenReturn(Set.of());

        pharmacyService.refreshPharmacies();

        ArgumentCaptor<List<Pharmacy>> captor = ArgumentCaptor.forClass(List.class);
        verify(pharmacyRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("가나약국", captor.getValue().get(0).getName());
    }

    // 외부 API가 빈 응답을 주면 멀쩡한 기존 데이터를 지우면 안 된다
    @Test
    void 응답이_비면_기존_데이터를_유지한다() {
        when(pharmacyApiClient.getPharmacies()).thenReturn(List.of());

        pharmacyService.refreshPharmacies();

        verify(pharmacyRepository, never()).deleteAll();
        verify(pharmacyRepository, never()).saveAll(any());
    }

    // ── 영업시간 파싱 ────────────────────────────────────────

    // JSON에서 종료시각이 숫자로 와 앞자리 0이 사라지는 경우가 있다 (930 → "0930")
    @Test
    void 영업시간은_네자리로_보정된다() {
        BusinessHour hour = BusinessHour.of("930", "1800");

        assertTrue(hour.isPresent());
        assertEquals("0930", hour.getStart());
        assertEquals("1800", hour.getEnd());
    }

    // 한쪽만 있으면 쓸 수 없는 정보라 아예 없는 것으로 본다
    @Test
    void 시작이나_종료가_없으면_영업시간이_없다() {
        assertFalse(BusinessHour.of("0900", null).isPresent());
        assertFalse(BusinessHour.of(null, "1800").isPresent());
        assertFalse(BusinessHour.of("", "").isPresent());
        assertNull(BusinessHour.of("0900", null).getStart());
    }
}
