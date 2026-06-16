package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@Component
public class GalmaetgilApiClient {

    // 갈맷길 코스는 23개라 한 번에 전부 조회
    private static final int NUM_OF_ROWS = 100;

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public GalmaetgilApiClient(
            RestClient.Builder builder,
            @Value("${galmaetgil.base-url}") String baseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder.requestFactory(factory).build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    public List<Item> getCourses() {
        // serviceKey는 이미 URL 인코딩된 값이므로 URI.create로 추가 인코딩을 막는다
        String url = baseUrl + "/getGalmaetGilInfo"
                + "?serviceKey=" + serviceKey
                + "&numOfRows=" + NUM_OF_ROWS
                + "&pageNo=1"
                + "&resultType=json";
        try {
            GalmaetgilApiResponse response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(GalmaetgilApiResponse.class);

            if (response == null || !response.isSuccess()) {
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
            }
            return response.items();
        } catch (RestClientException e) {
            // 타임아웃, 연결 실패, 4xx/5xx, 응답 파싱 실패 등
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }
}
