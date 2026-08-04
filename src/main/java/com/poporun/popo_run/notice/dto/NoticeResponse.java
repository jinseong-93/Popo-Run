package com.poporun.popo_run.notice.dto;

import com.poporun.popo_run.notice.entity.Notice;
import com.poporun.popo_run.notice.entity.NoticeType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

// 게시물 상세 — 목록(NoticeSummaryResponse)과 달리 본문(content)을 포함한다
public record NoticeResponse(
        @Schema(description = "게시물 ID", example = "1")
        Long noticeId,
        @Schema(description = "분류 (`NOTICE` | `EVENT`)", example = "EVENT")
        NoticeType type,
        @Schema(description = "제목", example = "여름 갈맷길 스탬프 이벤트")
        String title,
        @Schema(description = "본문", example = "8월 한 달간 갈맷길 3구간을 완주하면...")
        String content,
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

    public static NoticeResponse from(Notice notice) {
        return new NoticeResponse(notice.getId(), notice.getType(), notice.getTitle(),
                notice.getContent(), notice.getImageUrl(), notice.getStartAt(), notice.getEndAt(),
                notice.isPublished(), notice.getCreatedAt());
    }
}
