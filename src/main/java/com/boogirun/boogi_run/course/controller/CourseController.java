package com.boogirun.boogi_run.course.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.course.dto.CourseDetailResponse;
import com.boogirun.boogi_run.course.dto.CourseTrackResponse;
import com.boogirun.boogi_run.course.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "코스", description = "갈맷길 코스 및 경로")
@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @Operation(summary = "갈맷길 코스 목록",
            description = "9개 코스 23개 구간의 최소 정보 + 지도 표시용 전체 경로 좌표를 반환합니다. "
                    + "JWT를 담아 호출하면 각 구간의 즐겨찾기 여부(favorite)가 표시되고, 없이 호출하면 전부 false입니다.")
    @GetMapping
    public ApiResponse<List<CourseTrackResponse>> getCourses(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(courseService.getCourses(userId));
    }

    @Operation(summary = "단일 구간 조회",
            description = "특정 구간의 코스 상세 정보를 반환합니다(경로 좌표 제외). 예: /courses/1-1")
    @GetMapping("/{sectionId}")
    public ApiResponse<CourseDetailResponse> getCourse(@PathVariable String sectionId) {
        return ApiResponse.ok(courseService.getCourse(sectionId));
    }
}
