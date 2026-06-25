package com.boogirun.boogi_run.facility.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// 부산갈맷길편의시설안내(getgmgrestroominfo) 화장실 정보 응답 매핑
@JsonIgnoreProperties(ignoreUnknown = true)
public record RestroomApiResponse(Response response) {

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
            String name,                                  // 이름
            String gbn,                                   // 구분 (공중화장실 등)
            @JsonProperty("addr_r") String roadAddr,      // 도로명주소
            @JsonProperty("addr_j") String jibunAddr,     // 지번주소
            @JsonProperty("both_sexes") String bothSexes, // 남녀공용여부 (Y/N)
            @JsonProperty("tel_no") String telNo,         // 전화번호
            @JsonProperty("open_time") String openTime,   // 이용가능시간
            @JsonProperty("alarm_bell") String alarmBell, // 비상벨여부
            String course,                                // 코스
            String gugan,                                 // 구간
            String lat,                                   // 위도
            @JsonProperty("lon") String lng               // 경도 (실제 응답 필드명은 lon, 문서의 lng와 다름)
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
