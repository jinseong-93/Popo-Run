package com.boogirun.boogi_run.weather.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

// 기상청 단기예보 응답 (초단기실황/초단기예보 공용). body.items.item[] 중첩 구조.
@JsonIgnoreProperties(ignoreUnknown = true)
public record KmaResponse(Response response) {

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
            String category,     // T1H, PTY, REH, WSD, VEC, RN1, SKY ...
            String obsrValue,    // 초단기실황 관측값
            String fcstValue,    // 초단기예보 예보값
            String fcstTime      // 초단기예보 예보시각
    ) {
    }

    public boolean isSuccess() {
        return response != null
                && response.header() != null
                && "00".equals(response.header().resultCode());
    }

    public List<Item> items() {
        if (response == null || response.body() == null
                || response.body().items() == null
                || response.body().items().item() == null) {
            return List.of();
        }
        return response.body().items().item();
    }
}
