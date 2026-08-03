package com.poporun.popo_run.notice.repository;

import com.poporun.popo_run.notice.entity.Notice;
import com.poporun.popo_run.notice.entity.NoticeType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    // 앱 조회 — 게시된 것만
    List<Notice> findByPublishedTrueOrderByCreatedAtDesc();

    List<Notice> findByTypeAndPublishedTrueOrderByCreatedAtDesc(NoticeType type);

    // 백오피스 조회 — 초안 포함
    List<Notice> findAllByOrderByCreatedAtDesc();

    List<Notice> findByTypeOrderByCreatedAtDesc(NoticeType type);
}
