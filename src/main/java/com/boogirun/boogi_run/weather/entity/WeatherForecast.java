package com.boogirun.boogi_run.weather.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Map;

// 기상청 격자(nx,ny)별 현재 날씨 (시간당 배치로 갱신). 코드값은 그대로 저장하고 표시는 응답에서 변환.
@Entity
@Table(name = "weather_forecast")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WeatherForecast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private int nx;
    private int ny;
    private Double temp;        // T1H 기온(℃)
    private Integer skyCode;    // SKY 1맑음/3구름많음/4흐림
    private Integer ptyCode;    // PTY 0없음/1비/2비눈/3눈/4소나기
    private Integer humidity;   // REH 습도(%)
    private Double windSpeed;   // WSD 풍속(m/s)
    private Integer windDeg;    // VEC 풍향(deg)
    private Double rain1h;      // RN1 1시간 강수량(mm)

    @Builder
    private WeatherForecast(int nx, int ny, Double temp, Integer skyCode, Integer ptyCode,
                            Integer humidity, Double windSpeed, Integer windDeg, Double rain1h) {
        this.nx = nx;
        this.ny = ny;
        this.temp = temp;
        this.skyCode = skyCode;
        this.ptyCode = ptyCode;
        this.humidity = humidity;
        this.windSpeed = windSpeed;
        this.windDeg = windDeg;
        this.rain1h = rain1h;
    }

    // 기상청 category→value 맵으로부터 생성
    public static WeatherForecast of(int nx, int ny, Map<String, String> w) {
        return WeatherForecast.builder()
                .nx(nx).ny(ny)
                .temp(parseD(w.get("T1H")))
                .skyCode(parseI(w.get("SKY")))
                .ptyCode(parseI(w.get("PTY")))
                .humidity(parseI(w.get("REH")))
                .windSpeed(parseD(w.get("WSD")))
                .windDeg(parseI(w.get("VEC")))
                .rain1h(parseD(w.get("RN1")))
                .build();
    }

    private static Double parseD(String v) {
        try {
            return (v == null || v.isBlank()) ? null : Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Integer parseI(String v) {
        try {
            return (v == null || v.isBlank()) ? null : (int) Math.round(Double.parseDouble(v.trim()));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
