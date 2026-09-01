package com.poporun.popo_run.run.repository;

import com.poporun.popo_run.run.dto.RunTotals;
import com.poporun.popo_run.run.entity.RunningRecord;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RunningRecordRepository extends JpaRepository<RunningRecord, Long> {

    /**
     * 기간 필터 + 커서 기반 목록 조회.
     *
     * <p>기간(from·to)과 커서(cursorStartedAt·cursorId)는 각각 없으면 null을 넘긴다 —
     * 조합마다 메서드를 두지 않으려고 한 쿼리로 처리한다.
     * 정렬이 시작 시각순이라 커서도 시작 시각을 함께 비교해야 같은 시각의 기록이 건너뛰이지 않는다.
     */
    @Query("""
            SELECT r FROM RunningRecord r
            WHERE r.userId = :userId
              AND (:from IS NULL OR r.startedAt >= :from)
              AND (:to IS NULL OR r.startedAt < :to)
              AND (:cursorStartedAt IS NULL
                   OR r.startedAt < :cursorStartedAt
                   OR (r.startedAt = :cursorStartedAt AND r.id < :cursorId))
            ORDER BY r.startedAt DESC, r.id DESC
            """)
    List<RunningRecord> findPage(@Param("userId") Long userId,
                                 @Param("from") LocalDateTime from,
                                 @Param("to") LocalDateTime to,
                                 @Param("cursorStartedAt") LocalDateTime cursorStartedAt,
                                 @Param("cursorId") Long cursorId,
                                 Pageable pageable);

    /**
     * 기간 전체 집계 — 페이지·커서와 무관하게 그 기간의 총 건수와 총 거리를 구한다.
     * 화면 상단의 "8월 12회 · 128.4km"처럼 스크롤해도 바뀌지 않아야 하는 값이라 목록과 따로 센다.
     */
    @Query("""
            SELECT new com.poporun.popo_run.run.dto.RunTotals(
                       COUNT(r), COALESCE(SUM(r.distanceMeters), 0))
            FROM RunningRecord r
            WHERE r.userId = :userId
              AND (:from IS NULL OR r.startedAt >= :from)
              AND (:to IS NULL OR r.startedAt < :to)
            """)
    RunTotals findTotals(@Param("userId") Long userId,
                         @Param("from") LocalDateTime from,
                         @Param("to") LocalDateTime to);

    Optional<RunningRecord> findByIdAndUserId(Long id, Long userId);

    void deleteByUserId(Long userId);
}
