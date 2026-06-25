package com.boogirun.boogi_run.apilog.service;

import com.boogirun.boogi_run.apilog.entity.ApiCallLog;
import com.boogirun.boogi_run.apilog.repository.ApiCallLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ApiCallLogService {

    private final ApiCallLogRepository apiCallLogRepository;

    // 요청 처리와 분리된 별도 스레드에서 저장. 로깅 실패가 실제 응답에 영향 주지 않도록 격리.
    @Async
    @Transactional
    public void save(ApiCallLog apiCallLog) {
        try {
            apiCallLogRepository.save(apiCallLog);
        } catch (Exception e) {
            log.warn("API 호출 이력 저장 실패: {}", e.getMessage());
        }
    }
}
