package com.boogirun.boogi_run.batch;

import com.boogirun.boogi_run.weather.repository.AirStationRepository;
import com.boogirun.boogi_run.weather.repository.WeatherForecastRepository;
import com.boogirun.boogi_run.weather.service.WeatherService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// 날씨/미세먼지를 시간당 갱신하는 배치 (동적 데이터라 일일이 아닌 매시간)
@Slf4j
@Component
@RequiredArgsConstructor
public class WeatherBatch implements ApplicationRunner {

    private final WeatherService weatherService;
    private final WeatherForecastRepository weatherForecastRepository;
    private final AirStationRepository airStationRepository;

    // 기동 시 비어있는 데이터만 즉시 1회 적재 (배포 직후 빈 응답 방지)
    @Override
    public void run(ApplicationArguments args) {
        if (weatherForecastRepository.count() == 0) {
            refreshQuietly("날씨", weatherService::refreshWeather);
        }
        if (airStationRepository.count() == 0) {
            refreshQuietly("미세먼지", weatherService::refreshAirQuality);
        }
    }

    // 매시간 20분(KST)에 갱신. 기상청 실황(매시 10분~)·미세먼지(매시) 발표 이후라 최신값 확보.
    @Scheduled(cron = "0 20 * * * *", zone = "Asia/Seoul")
    public void refreshHourly() {
        log.info("날씨/미세먼지 시간당 갱신 시작");
        refreshQuietly("날씨", weatherService::refreshWeather);
        refreshQuietly("미세먼지", weatherService::refreshAirQuality);
    }

    // 한쪽 실패가 다른 쪽/앱 기동을 막지 않도록 격리
    private void refreshQuietly(String name, Runnable task) {
        try {
            task.run();
        } catch (Exception e) {
            log.warn("{} 갱신 실패: {}", name, e.getMessage());
        }
    }
}
