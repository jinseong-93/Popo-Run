package com.poporun.popo_run.course.dto;

import com.poporun.popo_run.course.entity.Course;
import io.swagger.v3.oas.annotations.media.Schema;

// 코스 상세용 — 코스 구간 정보 (좌표 없음, 경로는 GET /courses의 track 사용)
public record CourseDetailResponse(
        @Schema(description = "코스-구간 식별자", example = "1-1")
        String sectionId,
        @Schema(description = "코스명", example = "1코스")
        String courseName,
        @Schema(description = "코스 타입", example = "1")
        String courseType,
        @Schema(description = "구간명", example = "1-1 구간")
        String sectionName,
        @Schema(description = "전체 경유지", example = "임랑해수욕장 ~ 칠암항 ~ 일광해수욕장")
        String route,
        @Schema(description = "구간 상세 (거리/시간)", example = "임랑 - (2.5km/50분) - 칠암")
        String routeDetail,
        @Schema(description = "구간 총 거리 (km, 경로 좌표로 계산)", example = "11.36")
        double distanceKm,
        @Schema(description = "예상 소요시간 (분, 조깅 페이스 7분30초/km 기준)", example = "85")
        int estimatedMinutes,
        @Schema(description = "난이도 (하/중/상)", example = "하")
        String difficulty,
        @Schema(description = "코스 이미지 URL", example = "https://.../tour0101.jpg")
        String imageUrl
) {

    public static CourseDetailResponse from(Course course, double distanceKm, int estimatedMinutes) {
        return new CourseDetailResponse(
                course.getSectionId(),
                course.getCourseName(),
                course.getCourseType(),
                course.getSectionName(),
                course.getRoute(),
                course.getRouteDetail(),
                distanceKm,
                estimatedMinutes,
                course.getDifficulty(),
                course.getImageUrl());
    }
}
