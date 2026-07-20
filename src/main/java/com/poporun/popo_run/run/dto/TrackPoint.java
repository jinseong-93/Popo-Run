package com.poporun.popo_run.run.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// 경로 좌표 1점 (WGS84)
public record TrackPoint(
        @Schema(description = "위도", example = "35.1537")
        @NotNull(message = "좌표의 lat은 필수입니다.")
        Double lat,
        @Schema(description = "경도", example = "129.1185")
        @NotNull(message = "좌표의 lng는 필수입니다.")
        Double lng
) {
}
