package com.poporun.popo_run.run.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// 러닝 기록 저장 응답 — 생성된 기록의 키만 반환 (요약 화면은 앱이 가진 값으로 그림)
public record RunCreateResponse(
        @Schema(description = "저장된 기록 ID (상세·삭제에 사용)", example = "1")
        Long runId
) {
}
