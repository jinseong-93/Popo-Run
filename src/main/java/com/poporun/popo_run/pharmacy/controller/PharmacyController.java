package com.poporun.popo_run.pharmacy.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.pharmacy.dto.PharmacyResponse;
import com.poporun.popo_run.pharmacy.service.PharmacyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "약국", description = "갈맷길 구간 주변 약국")
@RestController
@RequiredArgsConstructor
public class PharmacyController {

    private final PharmacyService pharmacyService;

    @Operation(summary = "코스 구간별 약국",
            description = "해당 구간 출발·도착점 2km 이내의 약국을 반환합니다 (러너가 어느 방향으로 뛰든 커버, "
                    + "주차장과 같은 기준). 요일별 영업시간을 함께 주지만 **정보가 없는 요일은 키가 없으며, "
                    + "이는 휴무가 아니라 정보 없음**입니다. 매칭된 약국이 없으면 빈 배열입니다. "
                    + "예: /pharmacies/courses/2-2")
    @GetMapping("/pharmacies/courses/{sectionId}")
    public ApiResponse<List<PharmacyResponse>> getByCourse(@PathVariable String sectionId) {
        return ApiResponse.ok(pharmacyService.getByCourse(sectionId));
    }
}
