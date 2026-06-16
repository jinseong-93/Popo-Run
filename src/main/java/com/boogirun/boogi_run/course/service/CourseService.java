package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.CourseResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {

    private final GalmaetgilApiClient galmaetgilApiClient;

    public List<CourseResponse> getCourses() {
        return galmaetgilApiClient.getCourses().stream()
                .map(CourseResponse::from)
                .toList();
    }
}
