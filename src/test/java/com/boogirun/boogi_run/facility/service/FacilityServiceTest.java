package com.boogirun.boogi_run.facility.service;

import com.boogirun.boogi_run.facility.dto.RestroomApiResponse.Item;
import com.boogirun.boogi_run.facility.dto.RestroomResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FacilityServiceTest {

    @Mock
    private RestroomApiClient restroomApiClient;

    @InjectMocks
    private FacilityService facilityService;

    private Item restroom(String name, String course, String gugan) {
        return new Item(name, "공중화장실", "도로명", "지번", "N", "051-000-0000",
                "24시", "여자", course, gugan, "35.1", "129.1");
    }

    @Test
    void section이_없으면_전체를_반환한다() {
        when(restroomApiClient.getRestrooms()).thenReturn(List.of(
                restroom("A", "1", "1"), restroom("B", "2", "2")));

        List<RestroomResponse> result = facilityService.getRestrooms(null);

        assertEquals(2, result.size());
    }

    @Test
    void section이_있으면_해당_구간만_반환한다() {
        when(restroomApiClient.getRestrooms()).thenReturn(List.of(
                restroom("A", "1", "1"), restroom("B", "2", "2"), restroom("C", "2", "2")));

        List<RestroomResponse> result = facilityService.getRestrooms("2-2");

        assertEquals(2, result.size());
        assertEquals("2-2", result.get(0).sectionId());
        assertEquals("2-2", result.get(1).sectionId());
    }

    @Test
    void 외부_응답이_null이면_빈_목록을_반환한다() {
        when(restroomApiClient.getRestrooms()).thenReturn(null);

        assertEquals(0, facilityService.getRestrooms(null).size());
    }
}
