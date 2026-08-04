package com.poporun.popo_run.notice.dto;

import com.poporun.popo_run.notice.entity.NoticeType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

// 게시물 수정 요청 — 보낸 필드만 갱신 (null·빈 문자열은 무시)
public record NoticeUpdateRequest(
        @Schema(description = "분류 (선택, 보내면 갱신)", example = "EVENT")
        NoticeType type,

        @Schema(description = "제목 (선택, 보내면 갱신)", example = "여름 갈맷길 스탬프 이벤트")
        @Size(max = 200, message = "제목은 200자 이하여야 합니다.")
        String title,

        @Schema(description = "본문 (선택, 보내면 갱신)", example = "8월 한 달간 갈맷길 3구간을 완주하면...")
        String content,

        @Schema(description = "대표 이미지 URL (선택, 보내면 갱신)", example = "https://runimages.s3.ap-northeast-2.amazonaws.com/notice/event.jpg")
        String imageUrl,

        @Schema(description = "이벤트 시작 일시 (선택, 보내면 갱신)", example = "2026-08-01T00:00:00")
        LocalDateTime startAt,

        @Schema(description = "이벤트 종료 일시 (선택, 보내면 갱신)", example = "2026-08-31T23:59:59")
        LocalDateTime endAt,

        @Schema(description = "게시 여부 (선택, 보내면 갱신 — 초안↔게시 전환)", example = "true")
        Boolean published
) {
}
