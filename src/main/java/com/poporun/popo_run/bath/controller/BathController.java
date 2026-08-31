package com.poporun.popo_run.bath.controller;

import com.poporun.popo_run.bath.dto.BathResponse;
import com.poporun.popo_run.bath.service.BathService;
import com.poporun.popo_run.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "목욕장", description = "갈맷길 구간 주변 목욕탕·찜질방·사우나")
@RestController
@RequiredArgsConstructor
public class BathController {

    private final BathService bathService;

    @Operation(summary = "코스 구간별 목욕장",
            description = "해당 구간 출발·도착점 2km 이내의 목욕탕·찜질방·사우나를 반환합니다 "
                    + "(주차장·약국과 같은 기준). 영업중인 업소만 적재되어 있습니다. "
                    + "**영업시간 정보는 원본 데이터에 없어 제공하지 않습니다** — 방문 전 전화 확인이 필요합니다. "
                    + "매칭된 업소가 없으면 빈 배열입니다. 예: /baths/courses/2-2")
    @GetMapping("/baths/courses/{sectionId}")
    public ApiResponse<List<BathResponse>> getByCourse(@PathVariable String sectionId) {
        return ApiResponse.ok(bathService.getByCourse(sectionId));
    }
}
