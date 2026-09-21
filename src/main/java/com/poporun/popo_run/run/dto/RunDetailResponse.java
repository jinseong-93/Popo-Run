package com.poporun.popo_run.run.dto;

import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.run.dto.RunResponse.RunCourseInfo;
import com.poporun.popo_run.run.entity.RunningRecord;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;
import java.util.List;

// 러닝 기록 상세 — 요약 정보 + 실제 달린 경로 좌표
public record RunDetailResponse(
        @Schema(description = "기록 ID", example = "1")
        Long runId,
        @Schema(description = "달린 구간의 코스 정보 — 자유 러닝이면 null")
        RunCourseInfo course,
        @Schema(description = "러닝 시작 시각", example = "2026-07-20T07:30:00")
        LocalDateTime startedAt,
        @Schema(description = "러닝 종료 시각", example = "2026-07-20T08:10:00")
        LocalDateTime endedAt,
        @Schema(description = "총 거리(m)", example = "5200")
        int distanceMeters,
        @Schema(description = "운동 시간(초)", example = "2130")
        int durationSeconds,
        @Schema(description = "평균 페이스(초/km) — 거리가 0이면 null", example = "410")
        Integer paceSecondsPerKm,
        @Schema(description = "평균 케이던스(spm) — 앱이 보내지 않았으면 null", example = "168")
        Integer cadenceSpm,
        @Schema(description = "km별 페이스(초/km) — 각 값은 해당 1km 구간의 페이스. "
                + "distanceMeters가 1km로 나누어떨어지지 않으면 마지막 항목은 자투리 구간. "
                + "앱이 보내지 않았으면 null", example = "[418, 405, 409, 412, 404, 410]")
        List<Integer> splitPaces,
        @Schema(description = "경로 좌표 개수", example = "1240")
        int pointCount,
        @Schema(description = "실제 달린 GPS 경로 좌표 — 저장하지 않았으면 빈 배열")
        List<TrackPoint> track,
        @Schema(description = "기록 저장 시각", example = "2026-07-20T08:10:05")
        LocalDateTime createdAt
) {

    public static RunDetailResponse of(RunningRecord record, Course course,
                                       List<Integer> splitPaces, List<TrackPoint> track) {
        RunResponse summary = RunResponse.of(record, course);
        return new RunDetailResponse(
                summary.runId(),
                summary.course(),
                summary.startedAt(),
                summary.endedAt(),
                summary.distanceMeters(),
                summary.durationSeconds(),
                summary.paceSecondsPerKm(),
                summary.cadenceSpm(),
                splitPaces,
                summary.pointCount(),
                track,
                summary.createdAt());
    }
}
