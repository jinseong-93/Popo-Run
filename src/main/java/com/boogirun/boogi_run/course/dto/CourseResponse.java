package com.boogirun.boogi_run.course.dto;

import com.boogirun.boogi_run.course.entity.Course;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 갈맷길 코스 구간 정보 + 지도 표시용 경로 좌표(솎은 track)
public record CourseResponse(
        @Schema(description = "코스-구간 식별자 (track 조회용)", example = "1-1")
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
        @Schema(description = "난이도 (하/중/상)", example = "하")
        String difficulty,
        @Schema(description = "코스 이미지 URL", example = "https://.../tour0101.jpg")
        String imageUrl,
        @Schema(description = "지도 표시용 경로 좌표 (polyline). 목록은 가볍게 솎고, 단일 구간 조회는 거의 원본 해상도")
        List<Point> track
) {

    public static CourseResponse from(Course course, List<Point> track) {
        return new CourseResponse(
                course.getSectionId(),
                course.getCourseName(),
                course.getCourseType(),
                course.getSectionName(),
                course.getRoute(),
                course.getRouteDetail(),
                course.getDifficulty(),
                course.getImageUrl(),
                track);
    }
}
