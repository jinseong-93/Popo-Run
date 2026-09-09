package com.poporun.popo_run.courseguide.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// 홈 화면 코스 카드 리스트용 (GET /course-guides)
public record CourseGuideSummaryResponse(
        @Schema(description = "코스 번호 (1~9)", example = "1")
        int courseNo,

        @Schema(description = "코스명", example = "갈맷길 1코스")
        String name,

        @Schema(description = "출발 → 도착", example = "임랑 → 송정")
        String route,

        @Schema(description = "총 거리 (km)", example = "27.5")
        double distanceKm,

        @Schema(description = "예상 소요시간 (시간, 도보 기준)", example = "9")
        int durationHours,

        @Schema(description = "지형 구분", example = "해안길")
        String terrain,

        @Schema(description = "카드 이미지 URL", example = "https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-01.jpg")
        String imageUrl
) {
}
