package com.boogirun.boogi_run.restaurant.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// 한국관광공사 국문 관광정보 서비스(KorService2) 음식점(contentTypeId=39) 응답 매핑.
// locationBasedList2/areaBasedList2(목록)와 detailCommon2/detailIntro2(상세)가
// 동일한 envelope를 쓰므로, 필요한 필드를 모은 하나의 Item으로 모든 오퍼레이션을 처리한다.
@JsonIgnoreProperties(ignoreUnknown = true)
public record RestaurantApiResponse(Response response) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(Header header, Body body) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Header(String resultCode, String resultMsg) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Body(Items items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Items(List<Item> item) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            @JsonProperty("contentid") String contentId,        // 콘텐츠 ID
            @JsonProperty("contenttypeid") String contentTypeId, // 관광타입 ID (음식점=39)
            String title,             // 이름
            String addr1,             // 주소
            @JsonProperty("mapx") String mapX,  // 경도 (lng)
            @JsonProperty("mapy") String mapY,  // 위도 (lat)
            String firstimage,        // 대표이미지(원본)
            String firstimage2,       // 대표이미지(썸네일)
            String tel,               // 전화번호
            String overview,          // 개요 (detailCommon2)
            String homepage,          // 홈페이지 (detailCommon2)
            String firstmenu,         // 대표메뉴 (detailIntro2, 음식점 전용)
            String opentimefood,      // 영업시간 (detailIntro2)
            String restdatefood,      // 쉬는날 (detailIntro2)
            String parkingfood,       // 주차시설 (detailIntro2)
            String infocenterfood     // 문의/안내 (detailIntro2)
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
                || response.body().items() == null
                || response.body().items().item() == null) {
            return List.of();
        }
        return response.body().items().item();
    }
}
