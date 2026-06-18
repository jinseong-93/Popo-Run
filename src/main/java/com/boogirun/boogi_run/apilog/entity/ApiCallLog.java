package com.boogirun.boogi_run.apilog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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

    // 요청 파라미터/본문 (전체 저장)
    @Column(columnDefinition = "LONGTEXT")
    private String requestParam;

    // 응답 본문 (길이 제한 후 저장)
    @Column(columnDefinition = "TEXT")
    private String responseBody;

    @Column(nullable = false)
    private int statusCode;  // HTTP 상태코드 (성공/에러 구분)

    @Column(nullable = false)
    private LocalDateTime requestTime;

    @Column(nullable = false)
    private LocalDateTime responseTime;

    @Column(length = 1000)
    private String remark;  // 비고 (에러 메시지 등)

    @Builder
    public ApiCallLog(String txId, String clientIp, String apiPath, String requestParam,
                      String responseBody, int statusCode, LocalDateTime requestTime,
                      LocalDateTime responseTime, String remark) {
        this.txId = txId;
        this.clientIp = clientIp;
        this.apiPath = apiPath;
        this.requestParam = requestParam;
        this.responseBody = responseBody;
        this.statusCode = statusCode;
        this.requestTime = requestTime;
        this.responseTime = responseTime;
        this.remark = remark;
    }
}
