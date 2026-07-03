package com.boogirun.boogi_run.restaurant.dto;

import com.boogirun.boogi_run.restaurant.dto.RestaurantApiResponse.Item;
import io.swagger.v3.oas.annotations.media.Schema;

// 음식점 상세 (detailCommon2 + detailIntro2 병합, 앱 응답)
public record RestaurantDetailResponse(
        @Schema(description = "콘텐츠 ID", example = "3094599")
        String contentId,
        @Schema(description = "이름", example = "동원집")
        String title,
        @Schema(description = "주소", example = "서울특별시 중구 퇴계로27길 48 (초동)")
        String address,
        @Schema(description = "위도", example = "37.5633937314")
        double lat,
        @Schema(description = "경도", example = "126.9913616044")
        double lng,
        @Schema(description = "개요")
        String overview,
        @Schema(description = "홈페이지 (HTML 링크 형태)")
        String homepage,
        @Schema(description = "이미지 URL")
        String image,
        @Schema(description = "대표메뉴")
        String firstMenu,
        @Schema(description = "영업시간")
        String openTime,
        @Schema(description = "쉬는날")
        String restDate,
        @Schema(description = "주차 가능 여부")
        String parking
) {

    // common: detailCommon2 항목, intro: detailIntro2 항목 (없으면 null)
    public static RestaurantDetailResponse of(Item common, Item intro) {
        return new RestaurantDetailResponse(
                common.contentId(),
                common.title(),
                common.addr1(),
                parseDouble(common.mapY()),  // 위도
                parseDouble(common.mapX()),  // 경도
                common.overview(),
                common.homepage(),
                firstNonBlank(common.firstimage(), common.firstimage2()),
                intro == null ? null : intro.firstmenu(),
                intro == null ? null : intro.opentimefood(),
                intro == null ? null : intro.restdatefood(),
                intro == null ? null : intro.parkingfood());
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
