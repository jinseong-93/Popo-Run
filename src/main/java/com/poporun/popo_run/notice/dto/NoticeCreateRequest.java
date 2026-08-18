package com.poporun.popo_run.notice.dto;

import com.poporun.popo_run.notice.entity.Notice;
import com.poporun.popo_run.notice.entity.NoticeType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record NoticeCreateRequest(
        @Schema(description = "분류 (필수)", example = "NOTICE")
        @NotNull(message = "분류는 필수입니다.")
        NoticeType type,

        @Schema(description = "제목 (필수)", example = "포포런 v1.1 업데이트 안내")
        @NotBlank(message = "제목은 필수입니다.")
        @Size(max = 200, message = "제목은 200자 이하여야 합니다.")
        String title,

        @Schema(description = "본문 (필수)", example = "이번 업데이트로 러닝 기록 화면이 개선되었습니다.")
        @NotBlank(message = "본문은 필수입니다.")
        String content,

        @Schema(description = "대표 이미지 URL (선택, 주로 이벤트용)", example = "https://runimages.s3.ap-northeast-2.amazonaws.com/notice/event.jpg")
        String imageUrl,

        @Schema(description = "이벤트 시작일 (선택)", example = "2026-08-01")
        LocalDate startAt,

        @Schema(description = "이벤트 종료일 (선택)", example = "2026-08-31")
        LocalDate endAt,

        @Schema(description = "게시 여부 (기본 false — 초안으로 저장)", example = "true")
        boolean published
) {

    // content는 서비스에서 XSS 필터링을 거친 값을 받는다 (원본 content 필드를 그대로 쓰지 않음)
    public Notice toEntity(String sanitizedContent) {
        return Notice.builder()
                .type(type)
                .title(title)
                .content(sanitizedContent)
                .imageUrl(imageUrl)
                .startAt(startAt)
                .endAt(endAt)
                .published(published)
                .build();
    }
}
