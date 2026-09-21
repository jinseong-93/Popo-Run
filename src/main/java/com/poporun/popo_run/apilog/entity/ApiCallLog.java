package com.poporun.popo_run.apilog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

// API 호출 이력 (요청/응답을 한 행에 기록)
@Entity
@Table(name = "api_call_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApiCallLog {

    @Id
    private String txId;  // 20260618170233-0001 (yyyyMMddHHmmss + 일련번호)

    @Column(length = 45)
    private String clientIp;  // 호출 IP (IPv6 고려해 45)

    @Column(length = 512)
    private String apiPath;  // "GET /courses"

    @Column(length = 200)
    private String endpointDescription;  // "코스 목록 조회" — api_endpoint 카탈로그에서 매칭 (없으면 null)

    // 요청 파라미터/본문 (전체 저장)
    @Column(columnDefinition = "LONGTEXT")
    private String requestParam;

    // 응답 본문 (길이 제한 후 저장)
    @Column(columnDefinition = "TEXT")
    private String responseBody;

    @Column(nullable = false)
    private int statusCode;  // HTTP 상태코드

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private ApiCallResult result;  // 성공/실패 구분 (statusCode < 400 → SUCCESS)

    private Long callerId;  // 인증된 호출자 userId (로그인 전/비인증 호출은 null)

    @Column(length = 50)
    private String caller;  // 인증된 호출자 닉네임 (로그인 전/비인증 호출은 null)

    @Column(nullable = false)
    private LocalDateTime requestTime;

    @Column(nullable = false)
    private LocalDateTime responseTime;

    @Column(length = 1000)
    private String remark;  // 비고 (에러 메시지 등)

    @Builder
    public ApiCallLog(String txId, String clientIp, String apiPath, String endpointDescription,
                      String requestParam, String responseBody, int statusCode, ApiCallResult result,
                      Long callerId, String caller, LocalDateTime requestTime,
                      LocalDateTime responseTime, String remark) {
        this.txId = txId;
        this.clientIp = clientIp;
        this.apiPath = apiPath;
        this.endpointDescription = endpointDescription;
        this.requestParam = requestParam;
        this.responseBody = responseBody;
        this.statusCode = statusCode;
        this.result = result;
        this.callerId = callerId;
        this.caller = caller;
        this.requestTime = requestTime;
        this.responseTime = responseTime;
        this.remark = remark;
    }

    // 비동기 저장 스레드에서 userId로 조회한 닉네임을 채운다
    public void assignCaller(Long callerId, String caller) {
        this.callerId = callerId;
        this.caller = caller;
    }
}
