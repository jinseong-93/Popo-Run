package com.boogirun.boogi_run.wellness.dto;

import com.boogirun.boogi_run.wellness.WellnessTheme;
import com.boogirun.boogi_run.wellness.dto.WellnessApiResponse.Item;
import io.swagger.v3.oas.annotations.media.Schema;

// 웰니스 스팟 목록 항목 (앱 응답)
public record WellnessResponse(
        @Schema(description = "콘텐츠 ID (상세 조회 키)", example = "126108")
        String contentId,
        @Schema(description = "이름", example = "해운대온천센터")
        String title,
        @Schema(description = "주소", example = "부산광역시 해운대구 중동2로 16")
        String address,
        @Schema(description = "위도", example = "35.1634406103")
        double lat,
        @Schema(description = "경도", example = "129.1645768542")
        double lng,
        @Schema(description = "기준점에서의 거리(m)", example = "728")
        Integer distanceM,
        @Schema(description = "썸네일 이미지 URL")
        String thumbImage,
        @Schema(description = "웰니스 테마 코드", example = "EX050100")
        String theme,
        @Schema(description = "웰니스 테마 한글명", example = "온천/사우나/스파")
        String themeName
) {

    // distanceM: 기준점(코스 종료 지점)에서 계산한 거리. 위치기반/폴백 모두 동일하게 적용
    public static WellnessResponse from(Item item, Integer distanceM) {
        return new WellnessResponse(
                item.contentId(),
                item.title(),
                item.baseAddr(),
                parseDouble(item.mapY()),  // 위도
                parseDouble(item.mapX()),  // 경도
                distanceM,
                firstNonBlank(item.firstimage2(), item.firstimage()),
                item.wellnessThemaCd(),
                WellnessTheme.nameOf(item.wellnessThemaCd()));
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
