package com.poporun.popo_run.notification.repository;

import com.poporun.popo_run.notification.entity.Notification;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    // 안 읽은 알림 — 전체 반환(페이징 없음)
    List<Notification> findByUserIdAndReadAtIsNullOrderByIdDesc(Long userId);

    // 전체 알림 첫 페이지. id 역순이라 최신이 앞이다.
    List<Notification> findByUserIdOrderByIdDesc(Long userId, Pageable pageable);

    // 전체 알림 다음 페이지 — 커서(마지막으로 받은 id)보다 작은 것만.
    // offset이 아니라 커서를 쓰는 이유: 스크롤 중 새 알림이 들어와도 목록이 밀리지 않는다.
    List<Notification> findByUserIdAndIdLessThanOrderByIdDesc(Long userId, Long cursor, Pageable pageable);

    // 모두 읽음 — 건별 조회 없이 한 번에 갱신
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Notification n set n.readAt = :now where n.userId = :userId and n.readAt is null")
    int markAllRead(@Param("userId") Long userId, @Param("now") LocalDateTime now);

    // 탈퇴 시 정리
    void deleteByUserId(Long userId);

    // 공지·이벤트 삭제 시 그 게시물로 만들어진 알림도 함께 정리 (targetId는 공지·이벤트만 채운다)
    void deleteByTargetId(Long targetId);
}
