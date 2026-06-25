package com.boogirun.boogi_run.wellness.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

// 한국관광공사 웰니스 관광정보 서비스 응답 매핑.
// locationBasedList/areaBasedList(목록)와 detailCommon/detailIntro(상세)가
// 동일한 envelope를 쓰므로, 필요한 필드를 모은 하나의 Item으로 모든 오퍼레이션을 처리한다.
@JsonIgnoreProperties(ignoreUnknown = true)
public record WellnessApiResponse(Response response) {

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
            String contentId,        // 콘텐츠 ID
            String contentTypeId,    // 관광타입 ID
            String title,            // 이름
            String baseAddr,         // 주소
            String detailAddr,       // 상세주소
            String mapX,             // 경도 (lng)
            String mapY,             // 위도 (lat)
            String dist,             // 거리(m) — 위치기반 거리순 정렬 시
            String firstimage,       // 대표이미지(원본)
            String firstimage2,      // 대표이미지(썸네일)
            String tel,              // 전화번호
            String homepage,         // 홈페이지 (detailCommon)
            String overview,         // 개요 (detailCommon)
            String wellnessThemaCd,  // 웰니스 테마 코드
            String parking,          // 주차시설 (detailIntro)
            String usetime,          // 이용시간 (detailIntro)
            String restdate,         // 쉬는날 (detailIntro)
            String infocenter        // 문의/안내 (detailIntro)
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
