package com.poporun.popo_run.apilog.service;

import com.poporun.popo_run.apilog.entity.ApiCallLog;
import com.poporun.popo_run.apilog.repository.ApiCallLogRepository;
import com.poporun.popo_run.user.repository.UserRepository;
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
    private final UserRepository userRepository;

    // 요청 처리와 분리된 별도 스레드에서 저장. 로깅 실패가 실제 응답에 영향 주지 않도록 격리.
    // 인증된 호출이면 userId로 닉네임을 조회해 채운다 (요청 스레드가 아닌 이 스레드에서 DB 조회).
    @Async
    @Transactional
    public void save(ApiCallLog apiCallLog) {
        try {
            Long callerId = apiCallLog.getCallerId();
            if (callerId != null) {
                userRepository.findById(callerId)
                        .ifPresent(user -> apiCallLog.assignCaller(callerId, user.getNickname()));
            }
            apiCallLogRepository.save(apiCallLog);
        } catch (Exception e) {
            log.warn("API 호출 이력 저장 실패: {}", e.getMessage());
        }
    }
}
