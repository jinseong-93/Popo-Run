package com.poporun.popo_run.notification.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

// 전체 알림 조회(무한 스크롤)용 — 다음 페이지를 요청할 커서를 함께 준다
public record NotificationPageResponse(
        @Schema(description = "알림 목록 (최신순)")
        List<NotificationResponse> notifications,

        @Schema(description = "다음 페이지 요청 시 cursor로 넘길 값. 더 없으면 null", example = "8")
        Long nextCursor,

        @Schema(description = "더 불러올 알림이 있는지", example = "true")
        boolean hasNext
) {
    public static NotificationPageResponse of(List<NotificationResponse> notifications, boolean hasNext) {
        Long nextCursor = (hasNext && !notifications.isEmpty())
                ? notifications.get(notifications.size() - 1).notificationId()
                : null;
        return new NotificationPageResponse(notifications, nextCursor, hasNext);
    }
}
