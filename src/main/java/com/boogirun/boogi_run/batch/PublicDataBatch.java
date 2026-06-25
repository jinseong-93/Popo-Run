package com.boogirun.boogi_run.batch;

import com.boogirun.boogi_run.course.repository.CourseRepository;
import com.boogirun.boogi_run.course.service.CourseService;
import com.boogirun.boogi_run.facility.repository.ParkingRepository;
import com.boogirun.boogi_run.facility.repository.RestroomRepository;
import com.boogirun.boogi_run.facility.service.FacilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// 공공데이터(코스/화장실/주차장)를 DB에 적재·갱신하는 배치
@Slf4j
@Component
@RequiredArgsConstructor
public class PublicDataBatch implements ApplicationRunner {

    private final CourseService courseService;
    private final FacilityService facilityService;
    private final CourseRepository courseRepository;
    private final RestroomRepository restroomRepository;
    private final ParkingRepository parkingRepository;

    // 배포 직후 빈 테이블 방지: 기동 시 비어있는 데이터만 즉시 1회 적재
    @Override
    public void run(ApplicationArguments args) {
        if (courseRepository.count() == 0) {
            refreshQuietly("코스", courseService::refreshCourses);
        }
        if (restroomRepository.count() == 0) {
            refreshQuietly("화장실", facilityService::refreshRestrooms);
        }
        if (parkingRepository.count() == 0) {
            refreshQuietly("주차장", facilityService::refreshParkings);
        }
    }

    // 매일 오전 5시(KST) 공공데이터 갱신. 서버 시간대가 UTC라 zone 명시 필수.
    @Scheduled(cron = "0 0 5 * * *", zone = "Asia/Seoul")
    public void refreshDaily() {
        log.info("공공데이터 일일 갱신 시작");
        refreshQuietly("코스", courseService::refreshCourses);
        refreshQuietly("화장실", facilityService::refreshRestrooms);
        refreshQuietly("주차장", facilityService::refreshParkings);
    }

    // 한쪽 갱신 실패가 다른 쪽/앱 기동을 막지 않도록 격리
    private void refreshQuietly(String name, Runnable task) {
        try {
            task.run();
        } catch (Exception e) {
            log.warn("{} 갱신 실패: {}", name, e.getMessage());
        }
    }
}
