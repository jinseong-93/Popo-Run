package com.boogirun.boogi_run.wellness.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.wellness.dto.WellnessDetailResponse;
import com.boogirun.boogi_run.wellness.dto.WellnessResponse;
import com.boogirun.boogi_run.wellness.service.WellnessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "웰니스", description = "갈맷길 러닝 후 회복 스팟 (한국관광공사 웰니스 관광정보, 실시간)")
@RestController
@RequiredArgsConstructor
public class WellnessController {

    private final WellnessService wellnessService;

    @Operation(summary = "갈맷길 구간 인근 웰니스 스팟",
            description = "해당 구간 출발·종료 지점 양쪽 기준 반경 내 웰니스 스팟(온천·찜질방·스파·힐링 등 전체 테마)을 "
                    + "더 가까운 쪽 거리순으로 반환합니다(러너가 어느 방향으로 뛰든 커버). "
                    + "테마 구분은 응답의 theme/themeName으로 제공하니 프론트에서 필터하세요. "
                    + "양쪽 반경 내 없으면 부산 전역에서 가까운 순으로 안내합니다. 예: /wellness/courses/2-2?radius=10000")
    @GetMapping("/wellness/courses/{sectionId}")
    public ApiResponse<List<WellnessResponse>> getByCourse(
            @PathVariable String sectionId,
            @RequestParam(defaultValue = "10000") int radius) {
        return ApiResponse.ok(wellnessService.getByCourse(sectionId, radius));
    }

    @Operation(summary = "웰니스 스팟 상세",
            description = "콘텐츠 ID로 개요·이용시간·주차·쉬는날 등 상세 정보를 반환합니다.")
    @GetMapping("/wellness/{contentId}")
    public ApiResponse<WellnessDetailResponse> getDetail(@PathVariable String contentId) {
        return ApiResponse.ok(wellnessService.getDetail(contentId));
    }
}
