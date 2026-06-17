package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;

// 앱 시작 시 GPX 23개를 1회 파싱해 DB에 적재 (이미 적재돼 있으면 건너뜀)
@Slf4j
@Component
@RequiredArgsConstructor
public class TrackDataLoader implements ApplicationRunner {

    private final CourseTrackRepository courseTrackRepository;
    private final GpxParser gpxParser;
    private final ObjectMapper objectMapper;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (courseTrackRepository.count() > 0) {
            return;
        }

        Resource[] resources = new PathMatchingResourcePatternResolver()
                .getResources("classpath:gpx/*.gpx");
        for (Resource resource : resources) {
            String section = resource.getFilename().replace(".gpx", "");  // 1-1.gpx → 1-1
            String content = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            List<Point> points = gpxParser.parse(content);
            courseTrackRepository.save(CourseTrack.builder()
                    .section(section)
                    .pointCount(points.size())
                    .trackJson(objectMapper.writeValueAsString(points))
                    .build());
        }
        log.info("갈맷길 트랙 {}개 구간 적재 완료", resources.length);
    }
}
