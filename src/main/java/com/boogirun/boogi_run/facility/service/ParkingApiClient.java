package com.boogirun.boogi_run.facility.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.facility.dto.ParkingApiResponse;
import com.boogirun.boogi_run.facility.dto.ParkingApiResponse.Item;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.util.List;

@Component
public class ParkingApiClient {

    // 부산 공영주차장은 약 615건이라 한 번에 전부 조회
    private static final int NUM_OF_ROWS = 1000;

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public ParkingApiClient(
            RestClient.Builder builder,
            @Value("${parking.base-url}") String baseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(8)); // 전체 615건(~370KB)이라 화장실보다 여유
        this.restClient = builder.requestFactory(factory).build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    public List<Item> getParkings() {
        // serviceKey는 이미 URL 인코딩된 값이므로 URI.create로 추가 인코딩을 막는다
        String url = baseUrl + "/getPblcPrkngInfo"
                + "?serviceKey=" + serviceKey
                + "&numOfRows=" + NUM_OF_ROWS
                + "&pageNo=1"
                + "&resultType=json";
        try {
            ParkingApiResponse response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(ParkingApiResponse.class);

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
