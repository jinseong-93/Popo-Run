package com.boogirun.boogi_run.weather.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.boogirun.boogi_run.weather.GridConverter;
import com.boogirun.boogi_run.weather.GridConverter.Grid;
import com.boogirun.boogi_run.weather.dto.AirResponse.Item;
import com.boogirun.boogi_run.weather.dto.WeatherResponse;
import com.boogirun.boogi_run.weather.entity.AirStation;
import com.boogirun.boogi_run.weather.entity.WeatherForecast;
import com.boogirun.boogi_run.weather.repository.AirStationRepository;
import com.boogirun.boogi_run.weather.repository.WeatherForecastRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class WeatherService {

    private final KmaApiClient kmaApiClient;
    private final AirKoreaApiClient airKoreaApiClient;
    private final WeatherForecastRepository weatherForecastRepository;
    private final AirStationRepository airStationRepository;
    private final CourseTrackRepository courseTrackRepository;
    private final ObjectMapper objectMapper;

    // 코스 구간 출발점 기준 현재 날씨 + 미세먼지
    @Transactional(readOnly = true)
    public WeatherResponse getByCourse(String sectionId) {
        Point start = courseStartPoint(sectionId);
        Grid grid = GridConverter.toGrid(start.lat(), start.lng());
        WeatherForecast weather = weatherForecastRepository
                .findByNxAndNy(grid.nx(), grid.ny()).orElse(null);
        AirStation air = nearestStation(start.lat(), start.lng());
        return WeatherResponse.of(weather, air);
    }

    // 갈맷길 구간들이 속한 고유 격자마다 현재 날씨 적재 (시간당 배치)
    @Transactional
    public void refreshWeather() {
        Set<Grid> grids = courseTrackRepository.findAll().stream()
                .map(t -> startPoint(parseTrack(t.getTrackJson())))
                .filter(p -> p != null)
                .map(p -> GridConverter.toGrid(p.lat(), p.lng()))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<WeatherForecast> forecasts = new ArrayList<>();
        for (Grid g : grids) {
            try {
                Map<String, String> w = kmaApiClient.getWeather(g.nx(), g.ny());
                forecasts.add(WeatherForecast.of(g.nx(), g.ny(), w));
            } catch (Exception e) {
                log.warn("날씨 격자({},{}) 갱신 실패: {}", g.nx(), g.ny(), e.getMessage());
            }
        }
        if (forecasts.isEmpty()) {
            log.warn("날씨 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        weatherForecastRepository.deleteAllInBatch();
        weatherForecastRepository.saveAll(forecasts);
        log.info("날씨 {}개 격자 갱신 완료", forecasts.size());
    }

    // 부산 측정소 좌표 + 실시간 미세먼지 적재 (시간당 배치)
    @Transactional
    public void refreshAirQuality() {
        Map<String, Item> coords = airKoreaApiClient.getBusanStations().stream()
                .filter(i -> StringUtils.hasText(i.dmX()) && StringUtils.hasText(i.dmY()))
                .collect(Collectors.toMap(Item::stationName, Function.identity(), (a, b) -> a));

        List<AirStation> stations = airKoreaApiClient.getBusanRealtime().stream()
                .filter(r -> coords.containsKey(r.stationName()))
                .map(r -> AirStation.of(r, coords.get(r.stationName())))
                .toList();

        if (stations.isEmpty()) {
            log.warn("미세먼지 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        airStationRepository.deleteAllInBatch();
        airStationRepository.saveAll(stations);
        log.info("미세먼지 측정소 {}개 갱신 완료", stations.size());
    }

    // 좌표에 가장 가까운 측정소 (하버사인). 없으면 null.
    private AirStation nearestStation(double lat, double lng) {
        AirStation best = null;
        double bestDist = Double.MAX_VALUE;
        for (AirStation s : airStationRepository.findAll()) {
            double d = haversine(lat, lng, s.getLat(), s.getLng());
            if (d < bestDist) {
                bestDist = d;
                best = s;
            }
        }
        return best;
    }

    private Point courseStartPoint(String sectionId) {
        Point start = courseTrackRepository.findById(sectionId)
                .map(t -> startPoint(parseTrack(t.getTrackJson())))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (start == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return start;
    }

    private Point startPoint(List<Point> points) {
        return points.isEmpty() ? null : points.get(0);
    }

    private List<Point> parseTrack(String trackJson) {
        try {
            return objectMapper.readValue(trackJson, new TypeReference<List<Point>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }

    private double haversine(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
