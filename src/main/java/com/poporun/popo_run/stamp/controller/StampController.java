package com.poporun.popo_run.stamp.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.stamp.dto.StampResponse;
import com.poporun.popo_run.stamp.service.StampService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "스탬프", description = "갈맷길 구간 완주 스탬프")
@RestController
@RequestMapping("/stamps")
@RequiredArgsConstructor
public class StampController {

    private final StampService stampService;

    @Operation(summary = "스탬프 목록",
            description = "전체 스탬프를 내 획득 현황(획득 여부·횟수·최근 획득 시각)과 함께 반환합니다. "
                    + "미획득 스탬프도 포함되므로 스탬프북 화면을 그대로 그릴 수 있습니다. "
                    + "스탬프는 러닝 저장 시 completed=true로 지급되며(완주할 때마다 count가 올라감), 이 API는 조회만 합니다.")
    @GetMapping
    public ApiResponse<List<StampResponse>> getStamps(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(stampService.getMyStamps(userId));
    }
}
