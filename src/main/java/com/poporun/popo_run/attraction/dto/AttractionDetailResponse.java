package com.poporun.popo_run.attraction.dto;

import com.poporun.popo_run.attraction.dto.AttractionApiResponse.Item;
import io.swagger.v3.oas.annotations.media.Schema;

// 관광지 상세 (detailCommon2 + detailIntro2 병합, 앱 응답)
public record AttractionDetailResponse(
        @Schema(description = "콘텐츠 ID", example = "129156")
        String contentId,
        @Schema(description = "이름", example = "가덕도 등대")
        String title,
        @Schema(description = "주소", example = "부산광역시 강서구 외양포로 10")
        String address,
        @Schema(description = "위도", example = "35.0006471157")
        double lat,
        @Schema(description = "경도", example = "128.8295937487")
        double lng,
        @Schema(description = "개요")
        String overview,
        @Schema(description = "홈페이지 (HTML 링크 형태)")
        String homepage,
        @Schema(description = "이미지 URL")
        String image,
        @Schema(description = "이용시간", example = "상시 개방")
        String useTime,
        @Schema(description = "쉬는날", example = "연중무휴")
        String restDate,
        @Schema(description = "주차", example = "가능<br>요금 (무료)")
        String parking,
        @Schema(description = "문의·안내 전화", example = "051-971-9710")
        String infoCenter
) {

    // common: detailCommon2 항목, intro: detailIntro2 항목 (없으면 null)
    public static AttractionDetailResponse of(Item common, Item intro) {
        return new AttractionDetailResponse(
                common.contentId(),
                common.title(),
                common.addr1(),
                parseDouble(common.mapY()),  // 위도
                parseDouble(common.mapX()),  // 경도
                common.overview(),
                common.homepage(),
                firstNonBlank(common.firstimage(), common.firstimage2()),
                intro == null ? null : intro.usetime(),
                intro == null ? null : intro.restdate(),
                intro == null ? null : intro.parking(),
                intro == null ? null : intro.infocenter());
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
