package com.poporun.popo_run.apilog.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// API 엔드포인트 카탈로그 — method + 경로 패턴과 그 기능의 한글 설명을 한 행에 보관.
// 앱 시작 시 컨트롤러의 @Operation(summary)를 스캔해 자동으로 채운다 (ApiEndpointCatalogInitializer).
@Entity
@Table(name = "api_endpoint",
        uniqueConstraints = @UniqueConstraint(name = "uk_api_endpoint_method_pattern",
                columnNames = {"http_method", "path_pattern"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ApiEndpoint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "http_method", nullable = false, length = 10)
    private String httpMethod;  // GET / POST / ...

    @Column(name = "path_pattern", nullable = false, length = 200)
    private String pathPattern;  // "/runs/{runId}"

    @Column(length = 200)
    private String description;  // "러닝 기록 저장" — @Operation(summary), 없으면 null

    public ApiEndpoint(String httpMethod, String pathPattern, String description) {
        this.httpMethod = httpMethod;
        this.pathPattern = pathPattern;
        this.description = description;
    }

    public void updateDescription(String description) {
        this.description = description;
    }
}
