package com.boogirun.boogi_run.facility.service;

import com.boogirun.boogi_run.facility.dto.RestroomApiResponse.Item;
import com.boogirun.boogi_run.facility.dto.RestroomResponse;
import com.boogirun.boogi_run.facility.entity.Restroom;
import com.boogirun.boogi_run.facility.repository.RestroomRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacilityServiceTest {

    @Mock
    private RestroomApiClient restroomApiClient;
    @Mock
    private RestroomRepository restroomRepository;

    @InjectMocks
    private FacilityService facilityService;

    private Restroom restroom(String name, String sectionId) {
        return Restroom.builder()
                .name(name).type("공중화장실").sectionId(sectionId).lat(35.1).lng(129.1).build();
    }

    @Test
    void section이_없으면_전체를_DB에서_조회한다() {
        when(restroomRepository.findAll()).thenReturn(List.of(
                restroom("A", "1-1"), restroom("B", "2-2")));

        List<RestroomResponse> result = facilityService.getRestrooms(null);

        assertEquals(2, result.size());
    }

    @Test
    void section이_있으면_해당_구간만_DB에서_조회한다() {
        when(restroomRepository.findBySectionId("2-2")).thenReturn(List.of(
                restroom("B", "2-2"), restroom("C", "2-2")));

        List<RestroomResponse> result = facilityService.getRestrooms("2-2");

        assertEquals(2, result.size());
        assertEquals("2-2", result.get(0).sectionId());
        assertEquals("2-2", result.get(1).sectionId());
    }

    @Test
    void 화장실을_외부API에서_받아_DB를_갱신한다() {
        // Item(name, gbn, addr_r, addr_j, both_sexes, tel_no, open_time, alarm_bell, course, gugan, lat, lon)
        Item item = new Item("수변공원 화장실", "공중화장실", "도로명", "지번", "N",
                "051-000-0000", "24시", "여자", "2", "2", "35.1", "129.1");
        when(restroomApiClient.getRestrooms()).thenReturn(List.of(item));

        facilityService.refreshRestrooms();

        verify(restroomRepository).deleteAllInBatch();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Restroom>> captor = ArgumentCaptor.forClass(List.class);
        verify(restroomRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("2-2", captor.getValue().get(0).getSectionId());
    }
}
