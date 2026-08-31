package com.poporun.popo_run.bath.service;

import com.poporun.popo_run.bath.dto.BathApiResponse;
import com.poporun.popo_run.bath.dto.BathApiResponse.Item;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 행정안전부 생활_목욕장업 조회서비스 클라이언트 (부산 영업중만 조회).
 *
 * <p>이 API는 <b>페이지당 100건이 상한</b>이라 다른 공공데이터 클라이언트와 달리 페이지를 순회한다.
 * 부산 영업중이 약 650건이라 7페이지 정도 돈다.
 */
@Slf4j
@Component
public class BathApiClient {

    private static final int NUM_OF_ROWS = 100;     // API 상한
    private static final int MAX_PAGES = 30;        // 폭주 방지 (현재 필요량의 4배)
    private static final String BUSAN = "부산";
    private static final String STATUS_OPEN = "01"; // 영업/정상

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public BathApiClient(
            RestClient.Builder builder,
            @Value("${bath.base-url}") String baseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = builder.requestFactory(factory).build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    public List<Item> getBaths() {
        List<Item> all = new ArrayList<>();
        int total = Integer.MAX_VALUE;
        for (int page = 1; page <= MAX_PAGES && all.size() < total; page++) {
            BathApiResponse response = fetch(page);
            total = response.totalCount();
            List<Item> items = response.items();
            if (items.isEmpty()) {
                break;
            }
            all.addAll(items);
        }
        if (all.size() < total) {
            // MAX_PAGES에 걸려 잘린 경우. 조용히 누락되지 않도록 남긴다.
            log.warn("목욕장 수신이 잘림 — 전체 {}건 중 {}건 (MAX_PAGES 상향 필요)", total, all.size());
        }
        return all;
    }

    private BathApiResponse fetch(int page) {
        // serviceKey는 이미 URL 인코딩된 값이므로 URI.create로 추가 인코딩을 막는다
        String url = baseUrl + "/info"
                + "?serviceKey=" + serviceKey
                + "&pageNo=" + page
                + "&numOfRows=" + NUM_OF_ROWS
                + "&returnType=JSON"
                + "&cond[ROAD_NM_ADDR::LIKE]=" + URLEncoder.encode(BUSAN, StandardCharsets.UTF_8)
                + "&cond[SALS_STTS_CD::EQ]=" + STATUS_OPEN;
        try {
            BathApiResponse response = restClient.get()
                    .uri(URI.create(url.replace("[", "%5B").replace("]", "%5D")))
                    .retrieve()
                    .body(BathApiResponse.class);
            if (response == null || !response.isSuccess()) {
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
            }
            return response;
        } catch (RestClientException e) {
            // 타임아웃, 연결 실패, 4xx/5xx, 응답 파싱 실패 등
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }
}
