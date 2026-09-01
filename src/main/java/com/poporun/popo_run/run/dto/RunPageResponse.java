package com.poporun.popo_run.run.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 러닝 기록 목록(무한 스크롤)용 — 다음 페이지를 요청할 커서를 함께 준다
public record RunPageResponse(
        @Schema(description = "러닝 기록 목록 (최신 시작 시각순)")
        List<RunResponse> runs,

        @Schema(description = "다음 페이지 요청 시 cursor로 넘길 값. 더 없으면 null", example = "21")
        Long nextCursor,

        @Schema(description = "더 불러올 기록이 있는지", example = "true")
        boolean hasNext
) {
    public static RunPageResponse of(List<RunResponse> runs, boolean hasNext) {
        Long nextCursor = (hasNext && !runs.isEmpty())
                ? runs.get(runs.size() - 1).runId()
                : null;
        return new RunPageResponse(runs, nextCursor, hasNext);
    }
}
