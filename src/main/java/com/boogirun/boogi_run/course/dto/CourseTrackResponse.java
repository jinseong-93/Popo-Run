package com.boogirun.boogi_run.course.dto;

import com.boogirun.boogi_run.course.entity.Course;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 코스 목록용 — 지도에 전체 경로를 그리기 위한 좌표 + 최소 메타 (상세 정보는 GET /courses/{sectionId})
public record CourseTrackResponse(
        @Schema(description = "코스-구간 식별자", example = "1-1")
        String sectionId,
        @Schema(description = "코스명", example = "1코스")
        String courseName,
        @Schema(description = "코스 타입", example = "1")
        String courseType,
        @Schema(description = "구간명", example = "1-1 구간")
        String sectionName,
        @Schema(description = "난이도 (하/중/상)", example = "하")
        String difficulty,
        @Schema(description = "즐겨찾기 여부 (JWT 없이 호출하면 항상 false)", example = "true")
        boolean favorite,
        @Schema(description = "지도 표시용 전체 경로 좌표 (polyline, 원본 해상도)")
        List<Point> track
) {

    public static CourseTrackResponse from(Course course, boolean favorite, List<Point> track) {
        return new CourseTrackResponse(
                course.getSectionId(),
                course.getCourseName(),
                course.getCourseType(),
                course.getSectionName(),
                course.getDifficulty(),
                favorite,
                track);
    }
}
