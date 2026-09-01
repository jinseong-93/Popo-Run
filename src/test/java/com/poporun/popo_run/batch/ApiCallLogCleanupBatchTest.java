package com.poporun.popo_run.batch;

import com.poporun.popo_run.apilog.repository.ApiCallLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiCallLogCleanupBatchTest {

    @Mock
    private ApiCallLogRepository apiCallLogRepository;

    @InjectMocks
    private ApiCallLogCleanupBatch batch;

    // 보관기간을 잘못 계산하면 최근 로그까지 지워지거나(장애 추적 불가) 영구 보관이 된다
    @Test
    void 보관기간이_지난_이력만_삭제한다() {
        when(apiCallLogRepository.deleteOlderThan(any())).thenReturn(1200);
        LocalDateTime before = LocalDateTime.now();

        batch.cleanupExpired();

        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(apiCallLogRepository).deleteOlderThan(captor.capture());
        LocalDateTime threshold = captor.getValue();

        LocalDateTime expected = before.minus(Duration.ofDays(ApiCallLogCleanupBatch.RETENTION_DAYS));
        // 실행 시각 차이만큼의 오차만 허용 — 30일 경계가 맞는지 확인
        assertTrue(!threshold.isBefore(expected.minusMinutes(1))
                        && !threshold.isAfter(expected.plusMinutes(1)),
                "삭제 기준 시각이 %d일 전이어야 한다: %s".formatted(
                        ApiCallLogCleanupBatch.RETENTION_DAYS, threshold));
    }
}
