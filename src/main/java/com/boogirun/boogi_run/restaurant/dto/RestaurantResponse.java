package com.boogirun.boogi_run.restaurant.dto;

import com.boogirun.boogi_run.restaurant.dto.RestaurantApiResponse.Item;
import io.swagger.v3.oas.annotations.media.Schema;

// 음식점 목록 항목 (앱 응답)
public record RestaurantResponse(
        @Schema(description = "콘텐츠 ID (상세 조회 키)", example = "3094599")
        String contentId,
        @Schema(description = "이름", example = "동원집")
        String title,
        @Schema(description = "주소", example = "서울특별시 중구 퇴계로27길 48 (초동)")
        String address,
        @Schema(description = "위도", example = "37.5633937314")
        double lat,
        @Schema(description = "경도", example = "126.9913616044")
        double lng,
        @Schema(description = "기준점(출발/종료 중 가까운 쪽)에서의 거리(m)", example = "676")
        Integer distanceM,
        @Schema(description = "썸네일 이미지 URL")
        String thumbImage
) {

    // distanceM: 출발/종료 지점 중 더 가까운 쪽에서 계산한 거리. 위치기반/폴백 모두 동일하게 적용
    public static RestaurantResponse from(Item item, Integer distanceM) {
        return new RestaurantResponse(
                item.contentId(),
                item.title(),
                item.addr1(),
                parseDouble(item.mapY()),  // 위도
                parseDouble(item.mapX()),  // 경도
                distanceM,
                firstNonBlank(item.firstimage2(), item.firstimage()));
    }

    private static double parseDouble(String v) {
        try {
            return (v == null || v.isBlank()) ? 0.0 : Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a;
        }
        return (b != null && !b.isBlank()) ? b : null;
    }
}
