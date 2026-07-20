package com.poporun.popo_run.run.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

// 러닝 기록 저장 요청 (러닝 종료 시 앱이 전송)
public record RunCreateRequest(
        @Schema(description = "달린 갈맷길 구간 식별자 — 자유 러닝(코스 무관)이면 생략", example = "2-2")
        String sectionId,

        @Schema(description = "러닝 시작 시각", example = "2026-07-20T07:30:00")
        @NotNull(message = "startedAt은 필수입니다.")
        LocalDateTime startedAt,

        @Schema(description = "러닝 종료 시각", example = "2026-07-20T08:10:00")
        @NotNull(message = "endedAt은 필수입니다.")
        LocalDateTime endedAt,

        @Schema(description = "총 거리(m)", example = "5200")
        @NotNull(message = "distanceMeters는 필수입니다.")
        @PositiveOrZero(message = "distanceMeters는 0 이상이어야 합니다.")
        Integer distanceMeters,

        @Schema(description = "운동 시간(초) — 일시정지 제외", example = "2130")
        @NotNull(message = "durationSeconds는 필수입니다.")
        @Positive(message = "durationSeconds는 1 이상이어야 합니다.")
        Integer durationSeconds,

        @Schema(description = "실제 달린 GPS 경로 좌표 배열 (선택)")
        @Size(max = 50000, message = "경로 좌표는 최대 50,000개까지 허용됩니다.")
        List<@Valid TrackPoint> track
) {

    @Schema(hidden = true)
    @AssertTrue(message = "endedAt은 startedAt 이후여야 합니다.")
    public boolean isPeriodValid() {
        return startedAt == null || endedAt == null || endedAt.isAfter(startedAt);
    }
}
