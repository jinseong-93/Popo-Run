package com.poporun.popo_run.run.dto;

// 기간 전체 집계 (페이지와 무관) — 목록 조회에서 SUM/COUNT 한 번으로 받아온다
public record RunTotals(long totalCount, long totalDistanceMeters) {
}
