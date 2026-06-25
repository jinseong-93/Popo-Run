package com.boogirun.boogi_run.facility.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.facility.dto.CourseFacilitiesResponse;
import com.boogirun.boogi_run.facility.dto.RestroomResponse;
import com.boogirun.boogi_run.facility.service.FacilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "편의시설", description = "갈맷길 주변 편의시설")
@RestController
@RequestMapping("/facilities")
@RequiredArgsConstructor
public class FacilityController {

    private final FacilityService facilityService;

    @Operation(summary = "갈맷길 화장실 목록",
            description = "갈맷길 주변 화장실 정보를 반환합니다. section 파라미터로 코스-구간별 필터 가능. 예: /facilities/restrooms?section=2-2")
    @GetMapping("/restrooms")
    public ApiResponse<List<RestroomResponse>> getRestrooms(
            @RequestParam(required = false) String section) {
        return ApiResponse.ok(facilityService.getRestrooms(section));
    }

    @Operation(summary = "코스 구간별 편의시설",
            description = "해당 구간의 화장실+주차장을 한 번에 반환합니다. 프론트가 타입별로 필터/표시. 예: /facilities/courses/2-2")
    @GetMapping("/courses/{sectionId}")
    public ApiResponse<CourseFacilitiesResponse> getCourseFacilities(@PathVariable String sectionId) {
        return ApiResponse.ok(facilityService.getCourseFacilities(sectionId));
    }
}
