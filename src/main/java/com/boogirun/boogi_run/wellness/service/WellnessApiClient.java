package com.boogirun.boogi_run.wellness.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.wellness.dto.WellnessApiResponse;
import com.boogirun.boogi_run.wellness.dto.WellnessApiResponse.Item;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.time.Duration;
import java.util.List;

// 한국관광공사 웰니스 관광정보 서비스 호출 (실시간)
@Component
public class WellnessApiClient {

    private static final String MOBILE_OS = "ETC";
    private static final String MOBILE_APP = "BoogiRun";
    private static final String LANG = "KOR";
    private static final String BUSAN_REGION_CODE = "26"; // 법정동 시도 코드(부산)

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public WellnessApiClient(
            RestClient.Builder builder,
            @Value("${wellness.base-url}") String baseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        // 결과 0건일 때 items가 빈 문자열("")로 와서 객체 역직렬화가 깨지는 것을 방지 (웰니스 한정)
        ObjectMapper mapper = new ObjectMapper()
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
                .configure(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT, true);
        this.restClient = builder
                .requestFactory(factory)
                .messageConverters(converters -> {
                    converters.removeIf(c -> c instanceof MappingJackson2HttpMessageConverter);
                    converters.add(new MappingJackson2HttpMessageConverter(mapper));
                })
                .build();
        this.baseUrl = baseUrl;
        this.serviceKey = serviceKey;
    }

    // 좌표 기준 반경 내 웰니스 목록 (거리순). lat/lng는 WGS84, 웰니스 API는 mapX=경도/mapY=위도.
    public List<Item> locationBased(double lat, double lng, int radius) {
        String url = baseUrl + "/locationBasedList?" + common(100)
                + "&arrange=E"
                + "&mapX=" + lng
                + "&mapY=" + lat
                + "&radius=" + radius;
        return call(url);
    }

    // 부산 전역 웰니스 목록 (좌표 없는 폴백용)
    public List<Item> busanAll() {
        String url = baseUrl + "/areaBasedList?" + common(100)
                + "&arrange=C"
                + "&lDongRegnCd=" + BUSAN_REGION_CODE;
        return call(url);
    }

    // 공통정보(개요/연락처/주소/좌표/이미지). 없으면 null
    public Item detailCommon(String contentId) {
        String url = baseUrl + "/detailCommon?" + common(10) + "&contentId=" + contentId;
        return first(call(url));
    }

    // 소개정보(주차/이용시간/쉬는날). 없으면 null
    public Item detailIntro(String contentId, String contentTypeId) {
        String url = baseUrl + "/detailIntro?" + common(10)
                + "&contentId=" + contentId
                + "&contentTypeId=" + contentTypeId;
        return first(call(url));
    }

    private String common(int numOfRows) {
        // serviceKey는 이미 URL 인코딩된 값이라 URI.create로 추가 인코딩을 막는다
        return "serviceKey=" + serviceKey
                + "&numOfRows=" + numOfRows
                + "&pageNo=1"
                + "&MobileOS=" + MOBILE_OS
                + "&MobileApp=" + MOBILE_APP
                + "&langDivCd=" + LANG
                + "&_type=json";
    }

    private List<Item> call(String url) {
        try {
            WellnessApiResponse response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(WellnessApiResponse.class);

            if (response == null || !response.isSuccess()) {
                throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
            }
            return response.items();
        } catch (RestClientException e) {
            // 타임아웃, 연결 실패, 4xx/5xx, 응답 파싱 실패 등
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }

    private Item first(List<Item> items) {
        return items.isEmpty() ? null : items.get(0);
    }
}
