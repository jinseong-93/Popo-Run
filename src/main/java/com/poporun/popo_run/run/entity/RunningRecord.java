package com.poporun.popo_run.run.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

// 러닝 기록 (앱이 러닝 종료 시 전송한 결과). 실제 달린 경로 좌표는 JSON으로 저장.
@Entity
@Table(name = "running_record",
        indexes = @Index(name = "idx_running_record_user_id", columnList = "user_id"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RunningRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    // 갈맷길 구간 식별자 (예: 2-2) — 자유 러닝(코스 무관)이면 null
    @Column(name = "section_id")
    private String sectionId;

    @Column(nullable = false)
    private LocalDateTime startedAt;

    @Column(nullable = false)
    private LocalDateTime endedAt;

    @Column(nullable = false)
    private int distanceMeters;

    // 운동 시간(초) — 일시정지 제외 값이라 종료-시작 시각과 다를 수 있음
    @Column(nullable = false)
    private int durationSeconds;

    // 평균 케이던스(spm) — 앱이 안 보내면 null
    @Column(name = "cadence_spm")
    private Integer cadenceSpm;

    // km별 페이스(초/km) JSON — "[418,405,409,412,404,410]". 앱이 안 보내면 null
    @Column(columnDefinition = "TEXT")
    private String splitPacesJson;

    // 구간을 끝까지 완주했는지 (앱이 판단해 보낸 값) — 안 보내면 false
    @Column(nullable = false)
    private boolean completed;

    @Column(nullable = false)
    private int pointCount;

    // [{"lat":35.31,"lng":129.26}, ...] 실제 달린 경로 좌표 JSON — 프론트가 안 보내면 null
    @Column(columnDefinition = "LONGTEXT")
    private String trackJson;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Builder
    public RunningRecord(Long userId, String sectionId, LocalDateTime startedAt, LocalDateTime endedAt,
                         int distanceMeters, int durationSeconds, Integer cadenceSpm,
                         String splitPacesJson, boolean completed, int pointCount, String trackJson) {
        this.userId = userId;
        this.sectionId = sectionId;
        this.startedAt = startedAt;
        this.endedAt = endedAt;
        this.distanceMeters = distanceMeters;
        this.durationSeconds = durationSeconds;
        this.cadenceSpm = cadenceSpm;
        this.splitPacesJson = splitPacesJson;
        this.completed = completed;
        this.pointCount = pointCount;
        this.trackJson = trackJson;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }
}
