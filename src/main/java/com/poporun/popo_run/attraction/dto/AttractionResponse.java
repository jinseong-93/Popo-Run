package com.poporun.popo_run.attraction.dto;

import com.poporun.popo_run.attraction.dto.AttractionApiResponse.Item;
import io.swagger.v3.oas.annotations.media.Schema;

// 관광지 목록 항목 (앱 응답)
public record AttractionResponse(
        @Schema(description = "콘텐츠 ID", example = "126508")
        String contentId,
        @Schema(description = "이름", example = "해운대해수욕장")
        String title,
        @Schema(description = "주소", example = "부산광역시 해운대구 해운대해변로 264")
        String address,
        @Schema(description = "위도", example = "35.1587")
        double lat,
        @Schema(description = "경도", example = "129.1604")
        double lng,
        @Schema(description = "코스 경로에서의 최단 거리(m) — 전체 조회에서는 null", example = "340")
        Integer distanceM,
        @Schema(description = "썸네일 이미지 URL")
        String thumbImage
) {

    public static AttractionResponse from(Item item, Integer distanceM) {
        return new AttractionResponse(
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
