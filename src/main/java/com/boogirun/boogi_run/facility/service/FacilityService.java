package com.boogirun.boogi_run.facility.service;

import com.boogirun.boogi_run.facility.dto.RestroomApiResponse.Item;
import com.boogirun.boogi_run.facility.dto.RestroomResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FacilityService {

    private final RestroomApiClient restroomApiClient;

    // section(예: 2-2)이 있으면 해당 코스-구간 화장실만, 없으면 전체 반환
    public List<RestroomResponse> getRestrooms(String section) {
        List<Item> items = restroomApiClient.getRestrooms();
        if (items == null) {
            return List.of();
        }
        return items.stream()
                .map(RestroomResponse::from)
                .filter(restroom -> !StringUtils.hasText(section) || section.equals(restroom.sectionId()))
                .toList();
    }
}
