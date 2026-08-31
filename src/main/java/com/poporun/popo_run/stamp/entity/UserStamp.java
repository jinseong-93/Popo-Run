package com.poporun.popo_run.stamp.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 스탬프 획득 이력 — "누가 어떤 스탬프를 언제 땄는가".
 *
 * <p>구간이 아니라 <b>스탬프 ID를 참조</b>한다. 나중에 어떤 종류의 스탬프가 추가돼도
 * 이 테이블은 그대로 쓸 수 있다.
 */
@Entity
@Table(name = "user_stamp",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_stamp_user_stamp",
                columnNames = {"user_id", "stamp_id"}),
        indexes = @Index(name = "idx_user_stamp_user_id", columnList = "user_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class UserStamp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "stamp_id", nullable = false)
    private Long stampId;

    // 어느 러닝으로 땄는지. 러닝과 무관한 스탬프가 생기면 null
    @Column(name = "run_id")
    private Long runId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime acquiredAt;

    @Builder
    private UserStamp(Long userId, Long stampId, Long runId) {
        this.userId = userId;
        this.stampId = stampId;
        this.runId = runId;
    }

    @PrePersist
    void onCreate() {
        this.acquiredAt = LocalDateTime.now();
    }
}
