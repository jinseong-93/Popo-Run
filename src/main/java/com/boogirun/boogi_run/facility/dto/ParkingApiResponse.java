package com.boogirun.boogi_run.facility.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// 부산광역시 공영주차장 정보 서비스(getPblcPrkngInfo) 응답 매핑
@JsonIgnoreProperties(ignoreUnknown = true)
public record ParkingApiResponse(Response response) {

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
            @JsonProperty("pkNam") String name,             // 주차장명
            @JsonProperty("mgntNum") String mgntNum,        // 주차장관리번호
            @JsonProperty("doroAddr") String roadAddress,   // 소재지 도로명주소
            @JsonProperty("jibunAddr") String jibunAddress, // 소재지 지번주소
            @JsonProperty("pkFm") String type,              // 주차장유형 (노상/노외)
            @JsonProperty("pkCnt") String capacity,         // 주차구획수
            @JsonProperty("xCdnt") String lat,              // 위도 (필드명은 x지만 위도값)
            @JsonProperty("yCdnt") String lng               // 경도 (필드명은 y지만 경도값)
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
