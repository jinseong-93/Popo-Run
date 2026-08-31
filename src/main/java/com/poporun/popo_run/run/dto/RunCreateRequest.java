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

        @Schema(description = "평균 케이던스(spm, 분당 걸음 수) — 측정하지 못했으면 생략", example = "168")
        @Positive(message = "cadenceSpm은 1 이상이어야 합니다.")
        Integer cadenceSpm,

        @Schema(description = "km별 페이스(초/km) 배열 — 각 값은 해당 1km 구간의 페이스(누적 평균 아님). "
                + "배열 길이는 ceil(distanceMeters/1000)이고, distanceMeters가 1km로 나누어떨어지지 않으면 "
                + "마지막 항목은 자투리 구간의 환산 페이스다. 시간 기준은 durationSeconds와 동일(일시정지 제외). "
                + "측정하지 못했으면 생략",
                example = "[418, 405, 409, 412, 404, 410]")
        @Size(max = 200, message = "splitPaces는 최대 200개까지 허용됩니다.")
        List<@Positive(message = "splitPaces의 각 값은 1 이상이어야 합니다.") Integer> splitPaces,

        @Schema(description = "구간을 끝까지 완주했는지 — true면 해당 구간의 완주 스탬프가 지급된다. "
                + "서버는 거리로 완주를 추측하지 않으므로 코스 진행도를 아는 앱이 판단해서 보낸다. "
                + "sectionId가 없는 자유 러닝이면 무시된다. 보내지 않으면 미완주로 본다",
                example = "true")
        Boolean completed,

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
