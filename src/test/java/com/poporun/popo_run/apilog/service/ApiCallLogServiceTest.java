package com.poporun.popo_run.apilog.service;

import com.poporun.popo_run.apilog.entity.ApiCallLog;
import com.poporun.popo_run.apilog.entity.ApiCallResult;
import com.poporun.popo_run.apilog.repository.ApiCallLogRepository;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApiCallLogServiceTest {

    @Mock
    private ApiCallLogRepository apiCallLogRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApiCallLogService apiCallLogService;

    private ApiCallLog logWithCaller(Long callerId) {
        return ApiCallLog.builder()
                .txId("20260902120000-0001")
                .apiPath("GET /runs")
                .statusCode(200)
                .result(ApiCallResult.SUCCESS)
                .callerId(callerId)
                .requestTime(LocalDateTime.now())
                .responseTime(LocalDateTime.now())
                .build();
    }

    @Test
    void 인증된_호출은_userId로_닉네임을_조회해_채운다() {
        User user = mock(User.class);
        when(user.getNickname()).thenReturn("뽀로런");
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        apiCallLogService.save(logWithCaller(7L));

        ApiCallLog saved = captureSaved();
        assertEquals(7L, saved.getCallerId());
        assertEquals("뽀로런", saved.getCaller());
    }

    @Test
    void 비인증_호출은_User를_조회하지_않고_닉네임이_null이다() {
        apiCallLogService.save(logWithCaller(null));

        verifyNoInteractions(userRepository);
        assertNull(captureSaved().getCaller());
    }

    @Test
    void 탈퇴_등으로_userId가_없으면_닉네임은_null로_저장된다() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        apiCallLogService.save(logWithCaller(99L));

        ApiCallLog saved = captureSaved();
        assertEquals(99L, saved.getCallerId());
        assertNull(saved.getCaller());
    }

    private ApiCallLog captureSaved() {
        ArgumentCaptor<ApiCallLog> captor = ArgumentCaptor.forClass(ApiCallLog.class);
        verify(apiCallLogRepository).save(captor.capture());
        return captor.getValue();
    }
}
