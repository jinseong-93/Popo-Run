package com.boogirun.boogi_run.course.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/courses")
@RequiredArgsConstructor
public class CourseController {

    private final CourseService courseService;

    @GetMapping
    public ApiResponse<List<CourseResponse>> getCourses() {
        return ApiResponse.ok(courseService.getCourses());
    }
}
