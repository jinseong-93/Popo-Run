package com.poporun.popo_run.notice.dto;

import com.poporun.popo_run.notice.entity.Notice;
import com.poporun.popo_run.notice.entity.NoticeType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

// 게시물 목록 — 본문은 상세에서만 반환 (목록에서 긴 본문을 내려보내지 않음)
public record NoticeSummaryResponse(
        @Schema(description = "게시물 ID", example = "1")
        Long noticeId,
        @Schema(description = "분류 (`NOTICE` | `EVENT`)", example = "EVENT")
        NoticeType type,
        @Schema(description = "제목", example = "여름 갈맷길 스탬프 이벤트")
        String title,
        @Schema(description = "대표 이미지 URL (없으면 null)", example = "https://runimages.s3.ap-northeast-2.amazonaws.com/notice/event.jpg")
        String imageUrl,
        @Schema(description = "이벤트 시작 일시 (공지면 null)", example = "2026-08-01T00:00:00")
        LocalDateTime startAt,
        @Schema(description = "이벤트 종료 일시 (공지면 null)", example = "2026-08-31T23:59:59")
        LocalDateTime endAt,
        @Schema(description = "게시 여부 (백오피스 확인용, 앱 조회 결과는 항상 true)", example = "true")
        boolean published,
        @Schema(description = "등록 일시", example = "2026-08-03T10:00:00")
        LocalDateTime createdAt
) {

    public static NoticeSummaryResponse from(Notice notice) {
        return new NoticeSummaryResponse(notice.getId(), notice.getType(), notice.getTitle(),
                notice.getImageUrl(), notice.getStartAt(), notice.getEndAt(),
                notice.isPublished(), notice.getCreatedAt());
    }
}
