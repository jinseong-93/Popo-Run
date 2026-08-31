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
 * 스탬프 획득 이력 — "누가 어떤 스탬프를 몇 번, 언제 마지막으로 땄는가".
 *
 * <p>같은 스탬프를 여러 번 딸 수 있다. 행을 늘리지 않고 <b>한 행에서 횟수를 센다</b> —
 * 스탬프북은 "구간 완주 · 5회 · 최근 8/30" 형태로 보여주므로 개별 획득 시점은 필요 없고,
 * 필요해지면 러닝 기록({@code running_record.completed})으로 되짚을 수 있다.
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

    // 획득 횟수. 첫 획득이 1이다
    @Column(name = "acquired_count", nullable = false)
    private int count;

    // 가장 최근에 딴 러닝. 러닝과 무관한 스탬프가 생기면 null
    @Column(name = "run_id")
    private Long runId;

    // 가장 최근 획득 시각 (재획득할 때마다 갱신된다)
    @Column(nullable = false)
    private LocalDateTime acquiredAt;

    @Builder
    private UserStamp(Long userId, Long stampId, Long runId) {
        this.userId = userId;
        this.stampId = stampId;
        this.runId = runId;
        this.count = 1;
    }

    @PrePersist
    void onCreate() {
        this.acquiredAt = LocalDateTime.now();
    }

    // 같은 스탬프를 다시 땄을 때 — 횟수를 올리고 최근 획득 정보를 갱신한다
    public void acquireAgain(Long runId) {
        this.count++;
        this.runId = runId;
        this.acquiredAt = LocalDateTime.now();
    }
}
