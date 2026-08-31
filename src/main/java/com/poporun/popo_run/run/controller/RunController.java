package com.poporun.popo_run.run.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.run.dto.RunCreateRequest;
import com.poporun.popo_run.run.dto.RunCreateResponse;
import com.poporun.popo_run.run.dto.RunDetailResponse;
import com.poporun.popo_run.run.dto.RunResponse;
import com.poporun.popo_run.run.service.RunService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "러닝 기록", description = "러닝 기록 저장/조회/삭제")
@RestController
@RequestMapping("/runs")
@RequiredArgsConstructor
public class RunController {

    private final RunService runService;

    @Operation(summary = "러닝 기록 저장",
            description = "러닝 종료 시 결과를 저장합니다. sectionId가 있으면 갈맷길 구간 러닝(없는 구간이면 404), "
                    + "없으면 자유 러닝으로 저장됩니다. track(실제 달린 GPS 경로)은 선택입니다. "
                    + "요약 수치는 앱이 가진 값으로 그리므로 되돌려주지 않고, runId와 "
                    + "이 러닝으로 획득한 스탬프(acquiredStamps)만 반환합니다. "
                    + "completed=true면 완주 스탬프가 지급되며, 같은 구간을 다시 완주하면 획득 횟수(count)가 올라갑니다.")
    @PostMapping
    public ApiResponse<RunCreateResponse> createRun(@AuthenticationPrincipal Long userId,
                                                    @Valid @RequestBody RunCreateRequest request) {
        return ApiResponse.ok(runService.createRun(userId, request));
    }

    @Operation(summary = "내 러닝 기록 목록",
            description = "내 러닝 기록을 최신 시작 시각순으로 반환합니다 (경로 좌표 제외, 구간 러닝은 코스 정보 포함).")
    @GetMapping
    public ApiResponse<List<RunResponse>> getRuns(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(runService.getRuns(userId));
    }

    @Operation(summary = "러닝 기록 상세",
            description = "기록 하나를 실제 달린 경로 좌표와 함께 반환합니다. 내 기록이 아니거나 없으면 404.")
    @GetMapping("/{runId}")
    public ApiResponse<RunDetailResponse> getRun(@AuthenticationPrincipal Long userId,
                                                 @PathVariable Long runId) {
        return ApiResponse.ok(runService.getRun(userId, runId));
    }

    @Operation(summary = "러닝 기록 삭제",
            description = "기록을 삭제합니다. 내 기록이 아니거나 없으면 404.")
    @DeleteMapping("/{runId}")
    public ApiResponse<Void> deleteRun(@AuthenticationPrincipal Long userId,
                                       @PathVariable Long runId) {
        runService.deleteRun(userId, runId);
        return ApiResponse.ok();
    }
}
