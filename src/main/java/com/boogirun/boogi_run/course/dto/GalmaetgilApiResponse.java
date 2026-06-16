package com.boogirun.boogi_run.course.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

// 부산 갈맷길 코스 정보 서비스(getGalmaetGilInfo) 응답 매핑
@JsonIgnoreProperties(ignoreUnknown = true)
public record GalmaetgilApiResponse(Response response) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(Header header, Body body) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Header(String resultCode, String resultMsg) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Body(String totalCount, Items items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Items(List<Item> item) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            String kosNm,    // 코스명 (1코스)
            String kosType,  // 코스타입
            String kosTxt,   // 전체 경유지
            String img,      // 코스 이미지 URL
            String txt1,     // 구간 상세 (거리/시간)
            String title,    // 구간명 (1-1 구간)
            String txt2      // 난이도
    ) {
    }

    public boolean isSuccess() {
        return response != null
                && response.header() != null
                && "00".equals(response.header().resultCode());
    }

    public List<Item> items() {
        return response.body().items().item();
    }
}
