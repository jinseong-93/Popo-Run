package com.boogirun.boogi_run.course.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.dto.TrackResponse;
import com.boogirun.boogi_run.course.service.CourseService;
import com.boogirun.boogi_run.course.service.TrackService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "코스", description = "갈맷길 코스 및 경로")
@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final TrackService trackService;

    @Operation(summary = "갈맷길 코스 목록",
            description = "9개 코스 23개 구간 정보 + 지도 표시용 솎은 경로 좌표를 반환합니다.")
    @GetMapping
    public ApiResponse<List<CourseResponse>> getCourses() {
        return ApiResponse.ok(courseService.getCourses());
    }

    @Operation(summary = "구간 정밀 경로",
            description = "특정 구간의 정밀 좌표(약 1,000개)를 반환합니다. 예: /courses/track?section=1-1")
    @GetMapping("/track")
    public ApiResponse<TrackResponse> getTrack(@RequestParam String section) {
        return ApiResponse.ok(trackService.getTrack(section));
    }

    @Operation(summary = "단일 구간 조회",
            description = "특정 구간의 코스 정보 + 솎은 경로를 반환합니다. 예: /courses/1-1")
    @GetMapping("/{sectionId}")
    public ApiResponse<CourseResponse> getCourse(@PathVariable String sectionId) {
        return ApiResponse.ok(courseService.getCourse(sectionId));
    }
}
