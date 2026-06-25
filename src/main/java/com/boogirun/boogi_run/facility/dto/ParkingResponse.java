package com.boogirun.boogi_run.facility.dto;

import com.boogirun.boogi_run.facility.entity.Parking;
import io.swagger.v3.oas.annotations.media.Schema;

// 공영주차장 정보 (앱 응답)
public record ParkingResponse(
        @Schema(description = "주차장명", example = "해운대해수욕장 공영주차장")
        String name,
        @Schema(description = "유형 (노상/노외)", example = "노외")
        String type,
        @Schema(description = "도로명주소")
        String roadAddress,
        @Schema(description = "지번주소", example = "해운대구 우동 620-77")
        String jibunAddress,
        @Schema(description = "주차구획수", example = "120")
        int capacity,
        @Schema(description = "코스-구간 식별자", example = "2-2")
        String sectionId,
        @Schema(description = "위도", example = "35.1587")
        double lat,
        @Schema(description = "경도", example = "129.1604")
        double lng
) {

    public static ParkingResponse from(Parking parking) {
        return new ParkingResponse(
                parking.getName(),
                parking.getType(),
                parking.getRoadAddress(),
                parking.getJibunAddress(),
                parking.getCapacity(),
                parking.getSectionId(),
                parking.getLat(),
                parking.getLng());
    }
}
