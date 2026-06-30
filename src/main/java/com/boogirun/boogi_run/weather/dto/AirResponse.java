package com.boogirun.boogi_run.weather.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

// 에어코리아 응답 (대기오염 실시간 getCtprvnRltmMesureDnsty + 측정소목록 getMsrstnList 공용).
// body.items[] 직접 배열 구조. 필요한 필드만 모은 슈퍼셋 Item.
@JsonIgnoreProperties(ignoreUnknown = true)
public record AirResponse(Response response) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(Header header, Body body) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Header(String resultCode, String resultMsg) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Body(List<Item> items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Item(
            String stationName,  // 측정소명 (동)
            // --- 실시간 미세먼지 (getCtprvnRltmMesureDnsty) ---
            String dataTime,
            String pm10Value, String pm10Grade,
            String pm25Value, String pm25Grade,
            String khaiValue, String khaiGrade,
            // --- 측정소 좌표 (getMsrstnList, ver=1.1: dmX=경도, dmY=위도) ---
            String dmX, String dmY
    ) {
    }

    public List<Item> items() {
        if (response == null || response.body() == null || response.body().items() == null) {
            return List.of();
        }
        return response.body().items();
    }
}
