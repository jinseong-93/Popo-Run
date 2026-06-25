package com.boogirun.boogi_run.course.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 갈맷길 구간 경로 (지도 polyline용 좌표 배열)
public record TrackResponse(
        @Schema(description = "코스-구간 식별자", example = "1-1")
        String section,
        @Schema(description = "좌표 개수", example = "1024")
        int pointCount,
        @Schema(description = "정밀 경로 좌표 배열")
        List<Point> track
) {
}
