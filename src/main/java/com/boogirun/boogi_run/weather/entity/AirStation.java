package com.boogirun.boogi_run.weather.entity;

import com.boogirun.boogi_run.weather.dto.AirResponse.Item;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;

// 부산 측정소별 좌표 + 현재 미세먼지 (시간당 배치로 갱신). 좌표로 출발점 최근접 매칭.
@Entity
@Table(name = "air_station")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AirStation {

    @Id
    private String stationName;  // 측정소명(동) — 좌표/실시간 둘 다의 키

    private double lat;          // 위도 (측정소정보 dmY, ver=1.1)
    private double lng;          // 경도 (측정소정보 dmX, ver=1.1)
    private Integer pm10Value;   // PM10 농도(㎍/㎥)
    private Integer pm10Grade;   // PM10 등급 1~4
    private Integer pm25Value;   // PM2.5 농도
    private Integer pm25Grade;   // PM2.5 등급
    private Integer khaiValue;   // 통합대기환경수치
    private Integer khaiGrade;   // 통합대기환경지수 1~4
    private String dataTime;     // 측정일시

    @Builder
    private AirStation(String stationName, double lat, double lng,
                       Integer pm10Value, Integer pm10Grade, Integer pm25Value, Integer pm25Grade,
                       Integer khaiValue, Integer khaiGrade, String dataTime) {
        this.stationName = stationName;
        this.lat = lat;
        this.lng = lng;
        this.pm10Value = pm10Value;
        this.pm10Grade = pm10Grade;
        this.pm25Value = pm25Value;
        this.pm25Grade = pm25Grade;
        this.khaiValue = khaiValue;
        this.khaiGrade = khaiGrade;
        this.dataTime = dataTime;
    }

    // 실시간 항목(realtime) + 측정소 좌표 항목(coords)을 합쳐 생성
    public static AirStation of(Item realtime, Item coords) {
        return AirStation.builder()
                .stationName(realtime.stationName())
                .lat(parseD(coords.dmY()))   // dmY=위도
                .lng(parseD(coords.dmX()))   // dmX=경도
                .pm10Value(parseI(realtime.pm10Value()))
                .pm10Grade(parseI(realtime.pm10Grade()))
                .pm25Value(parseI(realtime.pm25Value()))
                .pm25Grade(parseI(realtime.pm25Grade()))
                .khaiValue(parseI(realtime.khaiValue()))
                .khaiGrade(parseI(realtime.khaiGrade()))
                .dataTime(realtime.dataTime())
                .build();
    }

    private static double parseD(String v) {
        try {
            return (StringUtils.hasText(v)) ? Double.parseDouble(v.trim()) : 0.0;
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }

    private static Integer parseI(String v) {
        if (!StringUtils.hasText(v) || "-".equals(v.trim())) {
            return null;
        }
        try {
            return (int) Math.round(Double.parseDouble(v.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
