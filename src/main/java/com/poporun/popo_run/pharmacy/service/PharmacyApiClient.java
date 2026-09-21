package com.poporun.popo_run.pharmacy.service;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.pharmacy.dto.PharmacyApiResponse;
import com.poporun.popo_run.pharmacy.dto.PharmacyApiResponse.Item;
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
import java.util.List;

// 국립중앙의료원 전국 약국정보 조회서비스 클라이언트 (부산 지역만 조회)
@Slf4j
@Component
public class PharmacyApiClient {

    // 부산 약국은 약 1,700건 — 한 번에 받는다 (넉넉히 잡아 페이지 순회를 없앰)
    private static final int NUM_OF_ROWS = 3000;
    private static final String SIDO = "부산광역시";

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public PharmacyApiClient(
            RestClient.Builder builder,
            @Value("${nmc.base-url}") String baseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        // 1,700건을 한 번에 받아 다른 API보다 응답이 길다
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.restClient = builder.requestFactory(factory).build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    public List<Item> getPharmacies() {
        // serviceKey는 이미 URL 인코딩된 값이므로 URI.create로 추가 인코딩을 막는다
        String url = baseUrl + "/getParmacyListInfoInqire"
                + "?serviceKey=" + serviceKey
                + "&Q0=" + URLEncoder.encode(SIDO, StandardCharsets.UTF_8)
                + "&numOfRows=" + NUM_OF_ROWS
                + "&pageNo=1"
                + "&_type=json";
        try {
            PharmacyApiResponse response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(PharmacyApiResponse.class);

            if (response == null || !response.isSuccess()) {
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
            }
            List<Item> items = response.items();
            // 한 번에 다 못 받았으면 적재가 조용히 누락되므로 로그로 드러낸다
            if (response.totalCount() > items.size()) {
                log.warn("약국 응답이 잘림 — 전체 {}건 중 {}건만 수신 (NUM_OF_ROWS 상향 필요)",
                        response.totalCount(), items.size());
            }
            return items;
        } catch (RestClientException e) {
            // 타임아웃, 연결 실패, 4xx/5xx, 응답 파싱 실패 등
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }
}
