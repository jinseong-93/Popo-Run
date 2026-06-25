package com.boogirun.boogi_run.facility.dto;

import com.boogirun.boogi_run.facility.entity.Restroom;
import io.swagger.v3.oas.annotations.media.Schema;

// 갈맷길 화장실 정보 (앱 응답)
public record RestroomResponse(
        @Schema(description = "화장실 이름", example = "광안리해수욕장 생활문화센터(지하) 공중화장실")
        String name,
        @Schema(description = "구분", example = "공중화장실")
        String type,
        @Schema(description = "도로명주소", example = "부산광역시 수영구 광안해변로 219")
        String roadAddress,
        @Schema(description = "지번주소", example = "부산광역시 수영구 광안동 192-20")
        String jibunAddress,
        @Schema(description = "남녀공용 여부", example = "false")
        boolean unisex,
        @Schema(description = "전화번호", example = "051-610-4445")
        String tel,
        @Schema(description = "이용가능시간", example = "24시")
        String openTime,
        @Schema(description = "비상벨 여부", example = "여자")
        String alarmBell,
        @Schema(description = "코스-구간 식별자", example = "2-2")
        String sectionId,
        @Schema(description = "위도", example = "35.15377436")
        double lat,
        @Schema(description = "경도", example = "129.118533")
        double lng
) {

    public static RestroomResponse from(Restroom restroom) {
        return new RestroomResponse(
                restroom.getName(),
                restroom.getType(),
                restroom.getRoadAddress(),
                restroom.getJibunAddress(),
                restroom.isUnisex(),
                restroom.getTel(),
                restroom.getOpenTime(),
                restroom.getAlarmBell(),
                restroom.getSectionId(),
                restroom.getLat(),
                restroom.getLng());
    }
}
