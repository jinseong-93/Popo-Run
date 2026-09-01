package com.poporun.popo_run.attraction.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// 한국관광공사 국문 관광정보 서비스(KorService2) 관광지(contentTypeId=12) 응답 매핑
@JsonIgnoreProperties(ignoreUnknown = true)
public record AttractionApiResponse(Response response) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(Header header, Body body) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Header(String resultCode, String resultMsg) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Body(Items items, Integer totalCount) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Items(List<Item> item) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @JsonProperty("contentid") String contentId,   // 콘텐츠 ID
            String title,             // 이름
            String addr1,             // 주소
            @JsonProperty("mapx") String mapX,  // 경도 (lng)
            @JsonProperty("mapy") String mapY,  // 위도 (lat)
            String firstimage,        // 대표이미지(원본)
            String firstimage2,       // 대표이미지(썸네일)
            String overview,          // 개요 (detailCommon2)
            String homepage,          // 홈페이지 (detailCommon2)
            String usetime,           // 이용시간 (detailIntro2, 관광지 전용)
            String restdate,          // 쉬는날 (detailIntro2)
            String parking,           // 주차 (detailIntro2)
            String infocenter         // 문의·안내 전화 (detailIntro2)
    ) {
    }

    public boolean isSuccess() {
        return response != null
                && response.header() != null
                && "0000".equals(response.header().resultCode());
    }

    // 결과 없음(빈 items)도 정상 응답으로 보고 빈 리스트를 돌려준다
    public List<Item> items() {
        if (response == null || response.body() == null
                || response.body().items() == null || response.body().items().item() == null) {
            return List.of();
        }
        return response.body().items().item();
    }
}
