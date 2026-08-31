package com.poporun.popo_run.bath.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

// 행정안전부 생활_목욕장업 조회서비스(public_baths/info) 응답 매핑
@JsonIgnoreProperties(ignoreUnknown = true)
public record BathApiResponse(Response response) {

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
            @JsonProperty("MNG_NO") String managementNo,     // 관리번호 (원본 고유키)
            @JsonProperty("BPLC_NM") String name,            // 사업장명
            @JsonProperty("ROAD_NM_ADDR") String roadAddress,// 도로명주소
            @JsonProperty("LOTNO_ADDR") String jibunAddress, // 지번주소
            @JsonProperty("TELNO") String tel,               // 전화번호
            @JsonProperty("BZSTAT_SE_NM") String businessType,// 업태 (공동탕업 / 찜질시설서비스영업 등)
            @JsonProperty("SWEATRM_YN") String sweatRoom,    // 찜질시설 유무 (Y/N)
            @JsonProperty("SALS_STTS_CD") String statusCode, // 영업상태코드 (01=영업/정상)
            @JsonProperty("CRD_INFO_X") String tmX,          // TM X (EPSG:5174)
            @JsonProperty("CRD_INFO_Y") String tmY           // TM Y (EPSG:5174)
    ) {
    }

    // 이 API는 성공 시 resultCode가 "0"이다 (다른 공공 API의 "00"과 다름)
    public boolean isSuccess() {
        return response != null
                && response.header() != null
                && "0".equals(response.header().resultCode());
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
