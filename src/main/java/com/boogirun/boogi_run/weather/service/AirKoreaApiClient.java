package com.boogirun.boogi_run.weather.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.weather.dto.AirResponse;
import com.boogirun.boogi_run.weather.dto.AirResponse.Item;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.util.List;

// 에어코리아 호출 — 부산 측정소 좌표(측정소정보) + 부산 실시간 미세먼지(대기오염정보)
@Component
public class AirKoreaApiClient {

    private static final String BUSAN = "%EB%B6%80%EC%82%B0"; // "부산" URL 인코딩

    private final RestClient restClient;
    private final String airBaseUrl;
    private final String stationBaseUrl;
    private final String serviceKey;

    public AirKoreaApiClient(
            RestClient.Builder builder,
            @Value("${airkorea.air-base-url}") String airBaseUrl,
            @Value("${airkorea.station-base-url}") String stationBaseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder.requestFactory(factory).build();
        this.airBaseUrl = airBaseUrl;
        this.stationBaseUrl = stationBaseUrl;
        this.serviceKey = serviceKey;
    }

    // 부산 측정소 목록 + 좌표 (ver=1.1: dmX=경도, dmY=위도). 거의 안 바뀜.
    public List<Item> getBusanStations() {
        String url = stationBaseUrl + "/getMsrstnList?serviceKey=" + serviceKey
                + "&returnType=json&numOfRows=100&pageNo=1&addr=" + BUSAN + "&ver=1.1";
        return call(url);
    }

    // 부산 전 측정소 실시간 미세먼지 (1회 호출로 전체)
    public List<Item> getBusanRealtime() {
        String url = airBaseUrl + "/getCtprvnRltmMesureDnsty?serviceKey=" + serviceKey
                + "&returnType=json&numOfRows=100&pageNo=1&sidoName=" + BUSAN + "&ver=1.3";
        return call(url);
    }

    private List<Item> call(String url) {
        try {
            AirResponse response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(AirResponse.class);
            if (response == null) {
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
            }
            return response.items();
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }
}
