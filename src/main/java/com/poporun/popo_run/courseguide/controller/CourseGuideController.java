package com.poporun.popo_run.courseguide.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.courseguide.dto.CourseGuideDetailResponse;
import com.poporun.popo_run.courseguide.dto.CourseGuideSummaryResponse;
import com.poporun.popo_run.courseguide.service.CourseGuideService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "코스 카드", description = "홈 화면 '어디로 달려볼까요?' 갈맷길 1~9코스 소개")
@RestController
@RequestMapping("/course-guides")
@RequiredArgsConstructor
public class CourseGuideController {

    private final CourseGuideService courseGuideService;

    @Operation(summary = "코스 카드 목록", description = "홈 화면에 뿌릴 1~9코스 카드(번호·코스명·구간·거리·시간·지형·이미지)를 순서대로 반환합니다.")
    @GetMapping
    public ApiResponse<List<CourseGuideSummaryResponse>> getCourseGuides() {
        return ApiResponse.ok(courseGuideService.getList());
    }

    @Operation(summary = "코스 카드 상세", description = "코스 번호(1~9)로 소개 문구·설명까지 포함한 상세를 반환합니다. 범위를 벗어나면 404.")
    @GetMapping("/{courseNo}")
    public ApiResponse<CourseGuideDetailResponse> getCourseGuide(@PathVariable int courseNo) {
        return ApiResponse.ok(courseGuideService.getDetail(courseNo));
    }
}
