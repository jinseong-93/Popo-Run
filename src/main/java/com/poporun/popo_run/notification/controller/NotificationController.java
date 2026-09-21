package com.poporun.popo_run.notification.controller;

import com.poporun.popo_run.common.response.ApiResponse;
import com.poporun.popo_run.notification.dto.NotificationPageResponse;
import com.poporun.popo_run.notification.dto.NotificationResponse;
import com.poporun.popo_run.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "알림", description = "공지·이벤트·스탬프·가입 완료 등 시스템 알림")
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private static final int DEFAULT_SIZE = 20;

    private final NotificationService notificationService;

    @Operation(summary = "안 읽은 알림 조회",
            description = "읽지 않은 알림을 최신순으로 **전부** 반환합니다(페이징 없음). "
                    + "홈 상단 알림 아이콘의 빨간 표시는 이 응답이 비었는지로 판단하면 됩니다.")
    @GetMapping("/unread")
    public ApiResponse<List<NotificationResponse>> getUnread(@AuthenticationPrincipal Long userId) {
        return ApiResponse.ok(notificationService.getUnread(userId));
    }

    @Operation(summary = "전체 알림 조회 (무한 스크롤)",
            description = "읽음 여부와 무관하게 최신순으로 반환합니다. 첫 호출은 `cursor` 없이, "
                    + "이후에는 직전 응답의 `nextCursor`를 넘기면 다음 묶음이 옵니다. "
                    + "`hasNext`가 false면 마지막입니다.")
    @GetMapping
    public ApiResponse<NotificationPageResponse> getAll(
            @AuthenticationPrincipal Long userId,
            @RequestParam(required = false) Long cursor,
            @RequestParam(defaultValue = "" + DEFAULT_SIZE) int size) {
        return ApiResponse.ok(notificationService.getAll(userId, cursor, size));
    }

    @Operation(summary = "알림 하나 읽음 처리",
            description = "알림을 눌러 상세로 들어갈 때 호출합니다. 이미 읽은 알림을 다시 호출해도 성공하며, "
                    + "최초 읽은 시각이 유지됩니다. 남의 알림이면 404입니다.")
    @PatchMapping("/{notificationId}/read")
    public ApiResponse<Void> markRead(@AuthenticationPrincipal Long userId,
                                      @PathVariable Long notificationId) {
        notificationService.markRead(userId, notificationId);
        return ApiResponse.ok();
    }

    @Operation(summary = "알림 모두 읽음 처리",
            description = "읽지 않은 알림을 모두 읽음으로 바꿉니다. 알림이 삭제되지는 않아 전체 조회에는 그대로 남습니다.")
    @PatchMapping("/read-all")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal Long userId) {
        notificationService.markAllRead(userId);
        return ApiResponse.ok();
    }
}
