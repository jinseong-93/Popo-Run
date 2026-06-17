package com.boogirun.boogi_run.course.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.dto.TrackResponse;
import com.boogirun.boogi_run.course.service.CourseService;
import com.boogirun.boogi_run.course.service.TrackService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;
    private final TrackService trackService;

    @GetMapping
    public ApiResponse<List<CourseResponse>> getCourses() {
        return ApiResponse.ok(courseService.getCourses());
    }

    // 구간 경로 좌표 (지도 polyline용). 예: /courses/track?section=1-1
    @GetMapping("/track")
    public ApiResponse<TrackResponse> getTrack(@RequestParam String section) {
        return ApiResponse.ok(trackService.getTrack(section));
    }
}
