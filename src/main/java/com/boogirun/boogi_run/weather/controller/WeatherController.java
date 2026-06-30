package com.boogirun.boogi_run.weather.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import com.boogirun.boogi_run.weather.dto.WeatherResponse;
import com.boogirun.boogi_run.weather.service.WeatherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "날씨", description = "코스 구간별 현재 날씨/미세먼지 (출발점 기준)")
@RestController
@RequiredArgsConstructor
public class WeatherController {

    private final WeatherService weatherService;

    @Operation(summary = "코스 구간 현재 날씨/미세먼지",
            description = "구간 출발점 기준 현재 날씨(격자)와 미세먼지(최근접 측정소)를 반환합니다. "
                    + "DB에 시간당 갱신된 값을 조회합니다. 예: /weather/courses/2-2")
    @GetMapping("/weather/courses/{sectionId}")
    public ApiResponse<WeatherResponse> getByCourse(@PathVariable String sectionId) {
        return ApiResponse.ok(weatherService.getByCourse(sectionId));
    }
}
