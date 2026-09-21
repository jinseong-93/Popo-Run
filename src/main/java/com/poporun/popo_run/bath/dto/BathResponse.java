package com.poporun.popo_run.bath.dto;

import com.poporun.popo_run.bath.entity.Bath;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Set;

// 목욕장 정보 (앱 응답)
public record BathResponse(
        @Schema(description = "사업장명", example = "해운대온천사우나")
        String name,
        @Schema(description = "도로명주소")
        String roadAddress,
        @Schema(description = "지번주소 (없으면 null)")
        String jibunAddress,
        @Schema(description = "전화번호 (없으면 null)", example = "051-000-0000")
        String tel,
        @Schema(description = "업태 (없으면 null)", example = "공동탕업")
        String businessType,
        @Schema(description = "찜질시설 보유 여부", example = "true")
        boolean sweatRoom,
        @Schema(description = "출발/도착점 2km 이내로 매칭된 코스-구간들", example = "[\"2-1\", \"2-2\"]")
        Set<String> sectionIds,
        @Schema(description = "위도", example = "35.1587")
        double lat,
        @Schema(description = "경도", example = "129.1604")
        double lng
) {

    public static BathResponse from(Bath bath) {
        return new BathResponse(
                bath.getName(),
                bath.getRoadAddress(),
                bath.getJibunAddress(),
                bath.getTel(),
                bath.getBusinessType(),
                bath.isSweatRoom(),
                bath.getSectionIds(),
                bath.getLat(),
                bath.getLng());
    }
}
