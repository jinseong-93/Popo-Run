package com.boogirun.boogi_run.restaurant.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.restaurant.dto.RestaurantDetailResponse;
import com.boogirun.boogi_run.restaurant.dto.RestaurantResponse;
import com.boogirun.boogi_run.restaurant.service.RestaurantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "맛집", description = "갈맷길 러닝 후 맛집 (한국관광공사 국문 관광정보 서비스, 실시간)")
@RestController
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;

    @Operation(summary = "갈맷길 구간 인근 음식점",
            description = "해당 구간 출발·종료 지점 양쪽 기준 반경 내 음식점을 더 가까운 쪽 거리순으로 반환합니다"
                    + "(러너가 어느 방향으로 뛰든 커버). 양쪽 반경 내 없으면 부산 전역에서 가까운 순으로 안내합니다. "
                    + "예: /restaurants/courses/2-2?radius=2000")
    @GetMapping("/restaurants/courses/{sectionId}")
    public ApiResponse<List<RestaurantResponse>> getByCourse(
            @PathVariable String sectionId,
            @RequestParam(defaultValue = "2000") int radius) {
        return ApiResponse.ok(restaurantService.getByCourse(sectionId, radius));
    }

    @Operation(summary = "음식점 상세",
            description = "콘텐츠 ID로 개요·대표메뉴·영업시간·주차·쉬는날 등 상세 정보를 반환합니다.")
    @GetMapping("/restaurants/{contentId}")
    public ApiResponse<RestaurantDetailResponse> getDetail(@PathVariable String contentId) {
        return ApiResponse.ok(restaurantService.getDetail(contentId));
    }
}
