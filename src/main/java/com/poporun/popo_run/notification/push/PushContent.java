package com.poporun.popo_run.notification.push;

import com.poporun.popo_run.notification.entity.NotificationType;

/**
 * 푸시로 보낼 내용. 인앱 알림(Notification)과 같은 문구를 쓰되, 앱이 탭했을 때 어디로 보낼지
 * 판단할 수 있도록 {@code type}·{@code targetId}를 함께 실어 보낸다 (딥링크용 data).
 */
public record PushContent(String title, String body, NotificationType type, Long targetId) {
}
