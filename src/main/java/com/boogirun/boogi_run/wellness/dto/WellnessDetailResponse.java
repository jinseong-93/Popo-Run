package com.boogirun.boogi_run.wellness.dto;

import com.boogirun.boogi_run.wellness.WellnessTheme;
import com.boogirun.boogi_run.wellness.dto.WellnessApiResponse.Item;
import io.swagger.v3.oas.annotations.media.Schema;

// 웰니스 스팟 상세 (detailCommon + detailIntro 병합, 앱 응답)
public record WellnessDetailResponse(
        @Schema(description = "콘텐츠 ID", example = "126108")
        String contentId,
        @Schema(description = "이름", example = "해운대온천센터")
        String title,
        @Schema(description = "웰니스 테마 코드", example = "EX050100")
        String theme,
        @Schema(description = "웰니스 테마 한글명", example = "온천/사우나/스파")
        String themeName,
        @Schema(description = "주소", example = "부산광역시 해운대구 중동2로 16")
        String address,
        @Schema(description = "위도", example = "35.1634406103")
        double lat,
        @Schema(description = "경도", example = "129.1645768542")
        double lng,
        @Schema(description = "개요")
        String overview,
        @Schema(description = "홈페이지 (HTML 링크 형태)")
        String homepage,
        @Schema(description = "이미지 URL")
        String image,
        @Schema(description = "문의/안내 전화", example = "051-740-7000")
        String infocenter,
        @Schema(description = "주차 가능 여부", example = "가능")
        String parking,
        @Schema(description = "이용시간")
        String usetime,
        @Schema(description = "쉬는날", example = "매주 수요일")
        String restdate
) {

    // common: detailCommon 항목, intro: detailIntro 항목 (없으면 null)
    public static WellnessDetailResponse of(Item common, Item intro) {
        return new WellnessDetailResponse(
                common.contentId(),
                common.title(),
                common.wellnessThemaCd(),
                WellnessTheme.nameOf(common.wellnessThemaCd()),
                common.baseAddr(),
                parseDouble(common.mapY()),  // 위도
                parseDouble(common.mapX()),  // 경도
                common.overview(),
                common.homepage(),
                firstNonBlank(common.firstimage(), common.firstimage2()),
                intro == null ? null : intro.infocenter(),
                intro == null ? null : intro.parking(),
                intro == null ? null : intro.usetime(),
                intro == null ? null : intro.restdate());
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
