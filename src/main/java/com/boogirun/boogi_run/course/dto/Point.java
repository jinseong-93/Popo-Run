package com.boogirun.boogi_run.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// 경로 좌표 한 점 (위경도)
public record Point(
        @Schema(description = "위도", example = "35.15377436")
        double lat,
        @Schema(description = "경도", example = "129.118533")
        double lng
) {
}
