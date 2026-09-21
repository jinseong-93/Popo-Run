package com.poporun.popo_run.run.dto;

import com.poporun.popo_run.stamp.dto.StampResponse;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 러닝 기록 저장 응답 — 기록의 키와, 이 러닝으로 획득한 스탬프
// (요약 수치는 앱이 가진 값으로 그리므로 되돌려주지 않는다)
public record RunCreateResponse(
        @Schema(description = "저장된 기록 ID (상세·삭제에 사용)", example = "1")
        Long runId,

        @Schema(description = "이 러닝으로 획득한 스탬프 — 획득한 게 없으면 빈 배열. "
                + "완주할 때마다 획득하므로 이미 가진 스탬프도 담기며, count가 이번 획득까지 반영된 횟수다")
        List<StampResponse> acquiredStamps
) {
}
