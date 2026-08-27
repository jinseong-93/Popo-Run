package com.poporun.popo_run.notification.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 사용자별 알림 한 건.
 *
 * <p>공지·이벤트처럼 전체 공통인 것도 <b>회원마다 행을 만든다</b>. 회원가입·스탬프 같은 개인 알림과
 * 한 목록에 섞여 최신순으로 페이징돼야 하는데, 공통 소스와 개인 소스를 조회 시점에 합치면
 * 커서 페이징이 매우 복잡해지기 때문이다.
 */
@Entity
@Table(name = "notification",
        indexes = @Index(name = "idx_notification_user_read", columnList = "user_id, read_at"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false)
    private String title;

    @Column(length = 500)
    private String body;

    // 공지·이벤트면 noticeId — 앱이 탭했을 때 상세로 이동하는 데 쓴다. 개인 알림이면 null.
    private Long targetId;

    // null이면 안 읽음. 읽은 시각을 남겨 두면 나중에 "언제 읽었나"도 알 수 있다.
    private LocalDateTime readAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    private Notification(Long userId, NotificationType type, String title, String body, Long targetId) {
        this.userId = userId;
        this.type = type;
        this.title = title;
        this.body = body;
        this.targetId = targetId;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // 이미 읽은 알림을 다시 읽어도 최초 읽은 시각을 유지한다
    public void markRead() {
        if (this.readAt == null) {
            this.readAt = LocalDateTime.now();
        }
    }

    public boolean isRead() {
        return this.readAt != null;
    }
}
