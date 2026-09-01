package com.poporun.popo_run.batch;

import com.poporun.popo_run.apilog.repository.ApiCallLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 보관기간이 지난 API 호출 이력을 지우는 배치.
 *
 * <p>이 로그에는 <b>호출 IP와 응답 본문(닉네임 등)</b>이 함께 담긴다 — 결합하면 개인을 식별할 수 있어
 * 무기한 보관하면 안 된다. 보관 목적(장애 추적·이상 트래픽 확인)은 최근 기록이면 충분하므로
 * {@value #RETENTION_DAYS}일만 남긴다.
 *
 * <p>이 배치가 없던 동안 2026-06부터 14만 건이 쌓였다. 개인정보처리방침의 보관기간 항목과
 * 이 값이 어긋나지 않게 함께 관리해야 한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiCallLogCleanupBatch {

    static final int RETENTION_DAYS = 30;

    private final ApiCallLogRepository apiCallLogRepository;

    // 매일 오전 4시 40분(KST). DB 백업(04:00)·탈퇴 이력 정리(04:30) 다음, 공공데이터 갱신(05:00) 전.
    @Scheduled(cron = "0 40 4 * * *", zone = "Asia/Seoul")
    @Transactional
    public void cleanupExpired() {
        LocalDateTime threshold = LocalDateTime.now().minus(Duration.ofDays(RETENTION_DAYS));
        int deleted = apiCallLogRepository.deleteOlderThan(threshold);
        if (deleted > 0) {
            log.info("보관기간({}일)이 지난 API 호출 이력 {}건 삭제", RETENTION_DAYS, deleted);
        }
    }
}
