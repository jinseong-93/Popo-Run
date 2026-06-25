package com.boogirun.boogi_run.controller;

import com.boogirun.boogi_run.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "공통", description = "서버 상태")
@RestController
public class HealthController {

    @Operation(summary = "헬스체크", description = "서버 상태를 확인합니다.")
    @GetMapping("/health")
    public ApiResponse<Void> health() {
        return ApiResponse.ok();
    }
}
