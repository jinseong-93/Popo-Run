package com.poporun.popo_run.courseguide.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// 코스 카드 상세용 (GET /course-guides/{courseNo}) — 리스트 필드 + 소개 문구
public record CourseGuideDetailResponse(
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

        @Schema(description = "한 줄 소개", example = "동해에서 시작하는 첫 러닝")
        String catchphrase,

        @Schema(description = "코스 설명", example = "임랑부터 송정까지 해수욕장을 잇는 부산 갈맷길의 출발점. 일출과 파도 소리를 벗 삼아 달리는 평탄한 해안 코스예요.")
        String description,

        @Schema(description = "이미지 URL", example = "https://runimages.s3.ap-northeast-2.amazonaws.com/course-guide/course-01.jpg")
        String imageUrl
) {
}
