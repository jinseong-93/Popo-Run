package com.poporun.popo_run.notification.dto;

import com.poporun.popo_run.notification.entity.Notification;
import com.poporun.popo_run.notification.entity.NotificationType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

public record NotificationResponse(
        @Schema(description = "알림 ID (읽음 처리·커서에 사용)", example = "12")
        Long notificationId,

        @Schema(description = "알림 종류")
        NotificationType type,

        @Schema(description = "제목", example = "새 공지가 등록되었습니다")
        String title,

        @Schema(description = "본문 요약 (없을 수 있음)", example = "9월 이벤트 안내")
        String body,

        @Schema(description = "이동 대상 ID — 공지·이벤트면 noticeId, 개인 알림이면 null", example = "3")
        Long targetId,

        @Schema(description = "읽음 여부", example = "false")
        boolean read,

        @Schema(description = "생성 시각", example = "2026-08-27T14:22:10")
        LocalDateTime createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getBody(),
                n.getTargetId(), n.isRead(), n.getCreatedAt());
    }
}
