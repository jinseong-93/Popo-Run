package com.boogirun.boogi_run.weather.dto;

import com.boogirun.boogi_run.weather.entity.AirStation;
import com.boogirun.boogi_run.weather.entity.WeatherForecast;
import io.swagger.v3.oas.annotations.media.Schema;

// 코스 구간 출발점 기준 현재 날씨 + 미세먼지 (코드값은 한글로 변환해 제공)
public record WeatherResponse(
        @Schema(description = "현재 날씨 (출발점 격자)")
        Weather weather,
        @Schema(description = "현재 미세먼지 (출발점 최근접 측정소)")
        AirQuality airQuality
) {

    public record Weather(
            @Schema(description = "기온(℃)", example = "24")
            Double temp,
            @Schema(description = "하늘상태", example = "맑음")
            String sky,
            @Schema(description = "강수형태", example = "없음")
            String precipitation,
            @Schema(description = "습도(%)", example = "78")
            Integer humidity,
            @Schema(description = "풍속(m/s)", example = "2.8")
            Double windSpeed,
            @Schema(description = "풍향(16방위)", example = "NE")
            String windBearing,
            @Schema(description = "1시간 강수량(mm)", example = "0.0")
            Double rain1h
    ) {
    }

    public record AirQuality(
            @Schema(description = "측정소명", example = "광안동")
            String station,
            @Schema(description = "PM10 농도(㎍/㎥)", example = "26")
            Integer pm10,
            @Schema(description = "PM10 등급", example = "좋음")
            String pm10Grade,
            @Schema(description = "PM2.5 농도(㎍/㎥)", example = "18")
            Integer pm25,
            @Schema(description = "PM2.5 등급", example = "좋음")
            String pm25Grade,
            @Schema(description = "통합대기환경지수", example = "60")
            Integer khai,
            @Schema(description = "통합대기 등급", example = "보통")
            String khaiGrade,
            @Schema(description = "측정시각", example = "2026-06-30 10:00")
            String measuredAt
    ) {
    }

    public static WeatherResponse of(WeatherForecast w, AirStation a) {
        return new WeatherResponse(toWeather(w), toAir(a));
    }

    private static Weather toWeather(WeatherForecast w) {
        if (w == null) {
            return null;
        }
        return new Weather(
                w.getTemp(),
                sky(w.getSkyCode()),
                pty(w.getPtyCode()),
                w.getHumidity(),
                w.getWindSpeed(),
                bearing(w.getWindDeg()),
                w.getRain1h());
    }

    private static AirQuality toAir(AirStation a) {
        if (a == null) {
            return null;
        }
        return new AirQuality(
                a.getStationName(),
                a.getPm10Value(), grade(a.getPm10Grade()),
                a.getPm25Value(), grade(a.getPm25Grade()),
                a.getKhaiValue(), grade(a.getKhaiGrade()),
                a.getDataTime());
    }

    private static String sky(Integer code) {
        if (code == null) {
            return null;
        }
        return switch (code) {
            case 1 -> "맑음";
            case 3 -> "구름많음";
            case 4 -> "흐림";
            default -> null;
        };
    }

    private static String pty(Integer code) {
        if (code == null) {
            return null;
        }
        return switch (code) {
            case 0 -> "없음";
            case 1 -> "비";
            case 2 -> "비/눈";
            case 3 -> "눈";
            case 4 -> "소나기";
            case 5 -> "빗방울";
            case 6 -> "빗방울눈날림";
            case 7 -> "눈날림";
            default -> null;
        };
    }

    private static String grade(Integer g) {
        if (g == null) {
            return null;
        }
        return switch (g) {
            case 1 -> "좋음";
            case 2 -> "보통";
            case 3 -> "나쁨";
            case 4 -> "매우나쁨";
            default -> null;
        };
    }

    private static final String[] BEARINGS = {
            "N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
            "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"};

    private static String bearing(Integer deg) {
        if (deg == null) {
            return null;
        }
        int idx = (int) ((deg + 11.25) / 22.5) % 16;
        if (idx < 0) {
            idx += 16;
        }
        return BEARINGS[idx];
    }
}
