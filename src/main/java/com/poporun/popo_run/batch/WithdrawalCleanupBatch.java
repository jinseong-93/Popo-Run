package com.poporun.popo_run.batch;

import com.poporun.popo_run.user.entity.WithdrawnUser;
import com.poporun.popo_run.user.repository.WithdrawnUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 재가입 쿨다운이 끝난 탈퇴 이력을 지우는 배치.
 *
 * <p>이력에는 카카오 회원번호만 들어 있지만 그것도 식별자이므로, 쿨다운이라는 보관 목적이
 * 사라지면 지워야 한다. 이 배치가 없으면 탈퇴 회원 식별자를 영구 보유하게 된다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WithdrawalCleanupBatch {

    private final WithdrawnUserRepository withdrawnUserRepository;

    // 매일 오전 4시 30분(KST). DB 백업(04:00)과 공공데이터 갱신(05:00) 사이의 한산한 시간.
    @Scheduled(cron = "0 30 4 * * *", zone = "Asia/Seoul")
    @Transactional
    public void cleanupExpired() {
        LocalDateTime threshold = LocalDateTime.now().minus(WithdrawnUser.REJOIN_COOLDOWN);
        int deleted = withdrawnUserRepository.deleteByWithdrawnAtBefore(threshold);
        if (deleted > 0) {
            log.info("재가입 쿨다운이 끝난 탈퇴 이력 {}건 삭제", deleted);
        }
    }
}
