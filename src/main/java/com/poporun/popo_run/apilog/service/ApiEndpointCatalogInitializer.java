package com.poporun.popo_run.apilog.service;

import com.poporun.popo_run.apilog.entity.ApiEndpoint;
import com.poporun.popo_run.apilog.repository.ApiEndpointRepository;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.condition.PathPatternsRequestCondition;
import org.springframework.web.servlet.mvc.condition.PatternsRequestCondition;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 앱 시작 시 컨트롤러 매핑을 스캔해 {@code api_endpoint} 카탈로그를 최신 상태로 맞춘다.
 *
 * <p>설명 문구는 각 API 메서드에 이미 달려 있는 {@code @Operation(summary = ...)}에서 가져온다
 * (프로젝트 컨벤션상 모든 API에 필수). 별도로 문구를 관리하지 않아 단일 출처가 유지된다.
 *
 * <p>이번 기동에 없는 엔드포인트 행은 지워 카탈로그가 "현재 API 목록"과 어긋나지 않게 한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ApiEndpointCatalogInitializer {

    private static final String BASE_PACKAGE = "com.poporun.popo_run";

    private final ApiEndpointRepository apiEndpointRepository;
    private final ApiEndpointCatalog catalog;

    // RequestMappingHandlerMapping 타입 빈은 actuator까지 있어 2개다. 주입 대신 이벤트의
    // 컨텍스트에서 MVC 것(빈 이름 requestMappingHandlerMapping)만 이름으로 꺼낸다.
    @EventListener(ApplicationReadyEvent.class)
    @Transactional
    public void rebuild(ApplicationReadyEvent event) {
        RequestMappingHandlerMapping handlerMapping = event.getApplicationContext()
                .getBean("requestMappingHandlerMapping", RequestMappingHandlerMapping.class);

        catalog.reset();
        Set<String> seen = new HashSet<>();
        int upserted = 0;

        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            HandlerMethod handler = entry.getValue();
            // springdoc·actuator·error 등 프로젝트 밖 컨트롤러는 카탈로그에서 제외
            if (!handler.getBeanType().getPackageName().startsWith(BASE_PACKAGE)) {
                continue;
            }

            String description = summaryOf(handler);
            Operation op = handler.getMethodAnnotation(Operation.class);
            if (op != null && op.hidden()) {
                continue;
            }

            for (String pattern : patternsOf(entry.getKey())) {
                for (String method : methodsOf(entry.getKey())) {
                    upsert(method, pattern, description);
                    catalog.put(method, pattern, description);
                    seen.add(method + " " + pattern);
                    upserted++;
                }
            }
        }

        int removed = 0;
        for (ApiEndpoint existing : apiEndpointRepository.findAll()) {
            if (!seen.contains(existing.getHttpMethod() + " " + existing.getPathPattern())) {
                apiEndpointRepository.delete(existing);
                removed++;
            }
        }
        log.info("API 엔드포인트 카탈로그 갱신: {}건 반영, {}건 제거", upserted, removed);
    }

    private void upsert(String method, String pattern, String description) {
        apiEndpointRepository.findByHttpMethodAndPathPattern(method, pattern)
                .ifPresentOrElse(
                        e -> {
                            if (description != null && !description.equals(e.getDescription())) {
                                e.updateDescription(description);
                            }
                        },
                        () -> apiEndpointRepository.save(new ApiEndpoint(method, pattern, description)));
    }

    private String summaryOf(HandlerMethod handler) {
        Operation op = handler.getMethodAnnotation(Operation.class);
        if (op == null || op.summary().isBlank()) {
            return null;
        }
        return op.summary();
    }

    // Spring Boot 3 기본은 PathPattern, 폴백으로 구식 AntPath도 본다
    private Set<String> patternsOf(RequestMappingInfo info) {
        PathPatternsRequestCondition pathPatterns = info.getPathPatternsCondition();
        if (pathPatterns != null) {
            return pathPatterns.getPatternValues();
        }
        PatternsRequestCondition patterns = info.getPatternsCondition();
        return patterns != null ? patterns.getPatterns() : Set.of();
    }

    // method 조건이 비어 있으면(=전체 method 허용) 카탈로그에 넣을 대표값이 없으므로 건너뛴다
    private Set<String> methodsOf(RequestMappingInfo info) {
        Set<String> methods = new HashSet<>();
        info.getMethodsCondition().getMethods().forEach(m -> methods.add(m.name()));
        return methods;
    }
}
