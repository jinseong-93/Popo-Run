package com.poporun.popo_run.attraction.service;

import com.poporun.popo_run.attraction.dto.AttractionApiResponse;
import com.poporun.popo_run.attraction.dto.AttractionApiResponse.Item;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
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

// 한국관광공사 국문 관광정보 서비스(KorService2) 관광지(contentTypeId=12) 호출 (실시간)
@Component
public class AttractionApiClient {

    private static final String MOBILE_OS = "ETC";
    private static final String MOBILE_APP = "PopoRun";
    private static final String CONTENT_TYPE_ID = "12"; // 관광지
    private static final String AREA_CODE = "6";        // 부산
    // 부산 관광지는 140건(2026-09 확인) — 한 번에 받아 페이지 순회를 없앤다
    private static final int NUM_OF_ROWS = 300;

    private final RestClient restClient;
    private final String baseUrl;
    private final String serviceKey;

    public AttractionApiClient(
            RestClient.Builder builder,
            @Value("${attraction.base-url}") String baseUrl,
            @Value("${galmaetgil.service-key}") String serviceKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        // 결과 0건일 때 items가 빈 문자열("")로 와서 객체 역직렬화가 깨지는 것을 방지 (공공데이터포털 계열 공통 이슈)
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

    // 공통정보(개요/홈페이지/주소/좌표/이미지). 없으면 null
    public Item detailCommon(String contentId) {
        return first(call(baseUrl + "/detailCommon2?" + common(10) + "&contentId=" + contentId));
    }

    // 소개정보(이용시간/쉬는날/주차/문의처). 없으면 null
    public Item detailIntro(String contentId) {
        return first(call(baseUrl + "/detailIntro2?" + common(10)
                + "&contentId=" + contentId
                + "&contentTypeId=" + CONTENT_TYPE_ID));
    }

    // 부산 관광지 전체. 코스별 조회도 이 결과를 받아 서버에서 경로와의 거리를 계산한다
    // (지점마다 locationBasedList2를 부르면 한 요청에 호출이 수십 번 나간다).
    public List<Item> busanAttractions() {
        return call(baseUrl + "/areaBasedList2?" + common(NUM_OF_ROWS)
                + "&areaCode=" + AREA_CODE
                + "&contentTypeId=" + CONTENT_TYPE_ID);
    }

    private String common(int numOfRows) {
        // serviceKey는 이미 URL 인코딩된 값이라 URI.create로 추가 인코딩을 막는다
        return "serviceKey=" + serviceKey
                + "&MobileOS=" + MOBILE_OS
                + "&MobileApp=" + MOBILE_APP
                + "&_type=json"
                + "&numOfRows=" + numOfRows
                + "&pageNo=1";
    }

    private List<Item> call(String url) {
        try {
            AttractionApiResponse response = restClient.get()
                    .uri(URI.create(url))
                    .retrieve()
                    .body(AttractionApiResponse.class);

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
