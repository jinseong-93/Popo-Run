package com.poporun.popo_run.run.dto;

import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.run.entity.RunningRecord;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

// 러닝 기록 요약 (저장 응답·목록용 — 경로 좌표 제외)
public record RunResponse(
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
        @Schema(description = "저장된 경로 좌표 개수", example = "1240")
        int pointCount,
        @Schema(description = "기록 저장 시각", example = "2026-07-20T08:10:05")
        LocalDateTime createdAt
) {

    public static RunResponse of(RunningRecord record, Course course) {
        return new RunResponse(
                record.getId(),
                RunCourseInfo.of(course),
                record.getStartedAt(),
                record.getEndedAt(),
                record.getDistanceMeters(),
                record.getDurationSeconds(),
                calcPaceSecondsPerKm(record.getDistanceMeters(), record.getDurationSeconds()),
                record.getCadenceSpm(),
                record.getPointCount(),
                record.getCreatedAt());
    }

    // 평균 페이스(초/km). 거리가 0이면 계산 불가 → null
    static Integer calcPaceSecondsPerKm(int distanceMeters, int durationSeconds) {
        if (distanceMeters <= 0) {
            return null;
        }
        return Math.toIntExact(Math.round(durationSeconds * 1000.0 / distanceMeters));
    }

    // 달린 구간의 코스 정보 (자유 러닝이면 null)
    public record RunCourseInfo(
            @Schema(description = "코스-구간 식별자", example = "2-2")
            String sectionId,
            @Schema(description = "코스명", example = "2코스")
            String courseName,
            @Schema(description = "구간명", example = "2-2 구간")
            String sectionName
    ) {

        public static RunCourseInfo of(Course course) {
            if (course == null) {
                return null;
            }
            return new RunCourseInfo(course.getSectionId(), course.getCourseName(), course.getSectionName());
        }
    }
}
