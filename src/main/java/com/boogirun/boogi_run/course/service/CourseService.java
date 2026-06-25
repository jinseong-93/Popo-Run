package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.entity.Course;
import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseRepository;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseService {

    // 지도 표시용으로 구간당 좌표를 이 개수까지 솎음 (정밀 좌표는 GET /courses/track)
    private static final int SIMPLIFY_TARGET = 200;

    private final GalmaetgilApiClient galmaetgilApiClient;
    private final CourseRepository courseRepository;
    private final CourseTrackRepository courseTrackRepository;
    private final TrackSimplifier trackSimplifier;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<CourseResponse> getCourses() {
        Map<String, List<Point>> trackMap = loadTrackMap();
        return courseRepository.findAll().stream()
                .map(course -> CourseResponse.from(course,
                        trackSimplifier.simplify(
                                trackMap.getOrDefault(course.getSectionId(), List.of()), SIMPLIFY_TARGET)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourse(String sectionId) {
        Course course = courseRepository.findById(sectionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        List<Point> full = courseTrackRepository.findById(sectionId)
                .map(track -> parseTrack(track.getTrackJson()))
                .orElse(List.of());
        return CourseResponse.from(course, trackSimplifier.simplify(full, SIMPLIFY_TARGET));
    }

    // 외부 API에서 코스 정보를 받아 DB를 통째로 갱신 (배치/기동 시 호출)
    @Transactional
    public void refreshCourses() {
        List<Item> items = galmaetgilApiClient.getCourses();
        if (items == null || items.isEmpty()) {
            log.warn("코스 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        courseRepository.deleteAllInBatch();
        courseRepository.saveAll(items.stream().map(Course::from).toList());
        log.info("코스 {}건 갱신 완료", items.size());
    }

    private Map<String, List<Point>> loadTrackMap() {
        Map<String, List<Point>> map = new HashMap<>();
        for (CourseTrack track : courseTrackRepository.findAll()) {
            map.put(track.getSection(), parseTrack(track.getTrackJson()));
        }
        return map;
    }

    private List<Point> parseTrack(String trackJson) {
        try {
            return objectMapper.readValue(trackJson, new TypeReference<List<Point>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
