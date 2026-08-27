package com.poporun.popo_run.notice.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.notice.dto.NoticeResponse;
import com.poporun.popo_run.notice.dto.NoticeSummaryResponse;
import com.poporun.popo_run.notice.entity.NoticeType;
import com.poporun.popo_run.notice.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "공지·이벤트", description = "앱에 노출되는 공지사항/이벤트 조회")
@Validated
@RestController
@RequestMapping("/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "공지·이벤트 목록",
            description = "게시된 공지·이벤트를 최신순으로 반환합니다 (본문 제외). "
                    + "type으로 공지(NOTICE)·이벤트(EVENT)만 걸러낼 수 있고, "
                    + "limit으로 개수를 제한할 수 있습니다 (홈 화면에 최신 6개만 노출하는 용도).")
    @GetMapping
    public ApiResponse<List<NoticeSummaryResponse>> getNotices(
            @RequestParam(required = false) NoticeType type,
            @RequestParam(required = false) @Positive(message = "limit은 1 이상이어야 합니다.") Integer limit) {
        return ApiResponse.ok(noticeService.getPublishedList(type, limit));
    }

    @Operation(summary = "공지·이벤트 상세",
            description = "본문을 포함한 게시물 상세를 반환합니다. 게시되지 않은 초안은 404입니다.")
    @GetMapping("/{noticeId}")
    public ApiResponse<NoticeResponse> getNotice(@PathVariable Long noticeId) {
        return ApiResponse.ok(noticeService.getPublishedDetail(noticeId));
    }
}
