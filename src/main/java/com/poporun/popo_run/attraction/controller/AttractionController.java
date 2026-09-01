package com.poporun.popo_run.attraction.controller;

import com.poporun.popo_run.attraction.dto.AttractionDetailResponse;
import com.poporun.popo_run.attraction.dto.AttractionResponse;
import com.poporun.popo_run.attraction.service.AttractionService;
import com.poporun.popo_run.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "관광지", description = "부산 관광지 (한국관광공사 국문 관광정보 서비스, 실시간)")
@RestController
@RequestMapping("/attractions")
@RequiredArgsConstructor
public class AttractionController {

    private final AttractionService attractionService;

    @Operation(summary = "부산 관광지 전체",
            description = "부산 지역 관광지를 전체 반환합니다 (한국관광공사 실시간 호출). "
                    + "거리 기준점이 없으므로 distanceM은 null입니다.")
    @GetMapping
    public ApiResponse<List<AttractionResponse>> getAll() {
        return ApiResponse.ok(attractionService.getAll());
    }

    @Operation(summary = "갈맷길 구간 인근 관광지",
            description = "해당 구간의 **경로 전체**에서 반경 내에 있는 관광지를 가까운 순으로 반환합니다. "
                    + "출발·도착점이 아니라 달리는 길 전체가 기준이라, 러닝 중 지나치는 관광지가 모두 걸립니다. "
                    + "반경 내에 없으면 빈 배열입니다. 예: /attractions/courses/2-2?radius=2000")
    @GetMapping("/courses/{sectionId}")
    public ApiResponse<List<AttractionResponse>> getByCourse(
            @PathVariable String sectionId,
            @RequestParam(defaultValue = "2000") int radius) {
        return ApiResponse.ok(attractionService.getByCourse(sectionId, radius));
    }

    @Operation(summary = "관광지 상세",
            description = "콘텐츠 ID로 개요·홈페이지·이용시간·쉬는날·주차·문의처를 반환합니다. "
                    + "목록에는 없는 정보라 카드를 눌렀을 때 호출하세요.")
    @GetMapping("/{contentId}")
    public ApiResponse<AttractionDetailResponse> getDetail(@PathVariable String contentId) {
        return ApiResponse.ok(attractionService.getDetail(contentId));
    }
}
