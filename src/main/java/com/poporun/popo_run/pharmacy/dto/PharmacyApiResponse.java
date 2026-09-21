package com.poporun.popo_run.pharmacy.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 국립중앙의료원 전국 약국정보 조회서비스(getParmacyListInfoInqire) 응답 매핑.
 *
 * <p>영업시간은 요일별로 필드가 나뉜다 — {@code dutyTime1s}(월 시작) ~ {@code dutyTime8c}(공휴일 종료),
 * 값은 {@code "0900"} 같은 4자리 시각이다. JSON에서 종료시각이 숫자(1800)로 오는 경우가 있어
 * 전부 String으로 받는다(Jackson이 숫자를 String으로 변환해준다).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PharmacyApiResponse(Response response) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(Header header, Body body) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Header(String resultCode, String resultMsg) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Body(Integer totalCount, Items items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Items(List<Item> item) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @JsonProperty("hpid") String hpid,           // 기관 식별자 (원본 고유키)
            @JsonProperty("dutyName") String name,       // 약국명
            @JsonProperty("dutyAddr") String address,    // 주소
            @JsonProperty("dutyTel1") String tel,        // 전화번호
            @JsonProperty("dutyMapimg") String direction,// 길 안내 (예: "1호선 토성역 8번출구")
            @JsonProperty("wgs84Lat") String lat,        // 위도 (WGS84)
            @JsonProperty("wgs84Lon") String lng,        // 경도 (WGS84)
            // 요일별 영업시간 — 1:월 ~ 5:금, 6:토, 7:일, 8:공휴일 / s:시작, c:종료
            @JsonProperty("dutyTime1s") String mondayStart,    @JsonProperty("dutyTime1c") String mondayEnd,
            @JsonProperty("dutyTime2s") String tuesdayStart,   @JsonProperty("dutyTime2c") String tuesdayEnd,
            @JsonProperty("dutyTime3s") String wednesdayStart, @JsonProperty("dutyTime3c") String wednesdayEnd,
            @JsonProperty("dutyTime4s") String thursdayStart,  @JsonProperty("dutyTime4c") String thursdayEnd,
            @JsonProperty("dutyTime5s") String fridayStart,    @JsonProperty("dutyTime5c") String fridayEnd,
            @JsonProperty("dutyTime6s") String saturdayStart,  @JsonProperty("dutyTime6c") String saturdayEnd,
            @JsonProperty("dutyTime7s") String sundayStart,    @JsonProperty("dutyTime7c") String sundayEnd,
            @JsonProperty("dutyTime8s") String holidayStart,   @JsonProperty("dutyTime8c") String holidayEnd
    ) {
    }

    public boolean isSuccess() {
        return response != null
                && response.header() != null
                && "00".equals(response.header().resultCode());
    }

    public List<Item> items() {
        if (response.body() == null || response.body().items() == null
                || response.body().items().item() == null) {
            return List.of();
        }
        return response.body().items().item();
    }

    public int totalCount() {
        return response.body() == null || response.body().totalCount() == null
                ? 0 : response.body().totalCount();
    }
}
