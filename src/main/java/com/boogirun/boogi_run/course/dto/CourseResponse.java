package com.boogirun.boogi_run.course.dto;

import com.boogirun.boogi_run.course.entity.Course;

import java.util.List;

// 갈맷길 코스 구간 정보 + 지도 표시용 경로 좌표(솎은 track)
public record CourseResponse(
        String sectionId,    // 1-1 (track 조회용 식별자)
        String courseName,   // 1코스
        String courseType,
        String sectionName,  // 1-1 구간
        String route,        // 전체 경유지
        String routeDetail,  // 구간 상세 (거리/시간)
        String difficulty,   // 난이도 (하/중/상)
        String imageUrl,     // 코스 이미지 URL
        List<Point> track    // 솎은 경로 좌표 (polyline). 정밀 좌표는 GET /courses/track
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
