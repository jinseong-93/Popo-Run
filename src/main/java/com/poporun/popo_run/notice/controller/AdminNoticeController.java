package com.poporun.popo_run.notice.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.notice.dto.NoticeCreateRequest;
import com.poporun.popo_run.notice.dto.NoticeResponse;
import com.poporun.popo_run.notice.dto.NoticeSummaryResponse;
import com.poporun.popo_run.notice.dto.NoticeUpdateRequest;
import com.poporun.popo_run.notice.entity.NoticeType;
import com.poporun.popo_run.notice.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "백오피스 - 공지·이벤트", description = "관리자(ADMIN) 전용 공지사항/이벤트 등록·수정·삭제")
@RestController
@RequestMapping("/admin/notices")
@RequiredArgsConstructor
public class AdminNoticeController {

    private final NoticeService noticeService;

    @Operation(summary = "[관리자] 공지·이벤트 목록",
            description = "게시되지 않은 초안까지 포함해 최신순으로 반환합니다.")
    @GetMapping
    public ApiResponse<List<NoticeSummaryResponse>> getNotices(
            @RequestParam(required = false) NoticeType type) {
        return ApiResponse.ok(noticeService.getAll(type));
    }

    @Operation(summary = "[관리자] 공지·이벤트 상세",
            description = "초안 포함 상세를 반환합니다 (수정 화면의 초기값 조회용).")
    @GetMapping("/{noticeId}")
    public ApiResponse<NoticeResponse> getNotice(@PathVariable Long noticeId) {
        return ApiResponse.ok(noticeService.get(noticeId));
    }

    @Operation(summary = "[관리자] 공지·이벤트 등록",
            description = "published를 false로 두면 초안으로 저장되어 앱에 노출되지 않습니다.")
    @PostMapping
    public ApiResponse<NoticeResponse> createNotice(@Valid @RequestBody NoticeCreateRequest request) {
        return ApiResponse.ok(noticeService.create(request));
    }

    @Operation(summary = "[관리자] 공지·이벤트 수정",
            description = "보낸 필드만 갱신합니다 (null·빈 문자열은 무시). published로 초안↔게시를 전환합니다.")
    @PatchMapping("/{noticeId}")
    public ApiResponse<NoticeResponse> updateNotice(@PathVariable Long noticeId,
                                                    @Valid @RequestBody NoticeUpdateRequest request) {
        return ApiResponse.ok(noticeService.update(noticeId, request));
    }

    @Operation(summary = "[관리자] 대표 이미지 업로드",
            description = "이미지를 S3에 업로드하고 URL을 반환합니다 (jpg·png·webp, 최대 5MB). "
                    + "반환된 URL을 등록/수정 요청의 imageUrl에 넣어 사용합니다. 게시물 저장과 분리돼 있어 작성 중에도 올릴 수 있습니다.")
    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> uploadImage(@RequestPart("image") MultipartFile image) {
        return ApiResponse.ok(noticeService.uploadImage(image));
    }

    @Operation(summary = "[관리자] 공지·이벤트 삭제", description = "게시물을 완전히 삭제합니다. 복구 불가.")
    @DeleteMapping("/{noticeId}")
    public ApiResponse<Void> deleteNotice(@PathVariable Long noticeId) {
        noticeService.delete(noticeId);
        return ApiResponse.ok();
    }
}
