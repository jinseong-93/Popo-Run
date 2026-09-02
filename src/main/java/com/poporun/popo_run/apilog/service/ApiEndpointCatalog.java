package com.poporun.popo_run.apilog.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

// method + 경로 패턴 → 한글 설명 인메모리 맵. 호출 이력을 남길 때마다 DB를 치지 않도록,
// 시작 시 ApiEndpointCatalogInitializer가 채워 넣고 이후에는 읽기만 한다.
@Component
public class ApiEndpointCatalog {

    private final ConcurrentMap<String, String> descriptions = new ConcurrentHashMap<>();

    public void put(String httpMethod, String pathPattern, String description) {
        if (description != null && !description.isBlank()) {
            descriptions.put(key(httpMethod, pathPattern), description);
        }
    }

    public void reset() {
        descriptions.clear();
    }

    // 매칭되는 설명이 없으면 null (404·인증 실패 등 핸들러에 닿지 못한 요청)
    public String describe(String httpMethod, String pathPattern) {
        if (httpMethod == null || pathPattern == null) {
            return null;
        }
        return descriptions.get(key(httpMethod, pathPattern));
    }

    private String key(String httpMethod, String pathPattern) {
        return httpMethod + " " + pathPattern;
    }
}
