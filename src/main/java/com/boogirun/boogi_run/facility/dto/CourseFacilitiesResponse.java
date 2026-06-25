package com.boogirun.boogi_run.facility.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 코스 구간별 편의시설 묶음 (한 번 호출로 타입별 반환, 프론트가 필터)
public record CourseFacilitiesResponse(
        @Schema(description = "해당 구간 화장실 목록")
        List<RestroomResponse> restrooms,
        @Schema(description = "해당 구간 주차장 목록")
        List<ParkingResponse> parkings
) {
}
