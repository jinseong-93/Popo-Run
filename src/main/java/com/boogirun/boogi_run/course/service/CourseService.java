package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.CourseDetailResponse;
import com.boogirun.boogi_run.course.dto.CourseTrackResponse;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.entity.Course;
import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseRepository;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.boogirun.boogi_run.favorite.entity.CourseFavorite;
import com.boogirun.boogi_run.favorite.repository.CourseFavoriteRepository;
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
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CourseService {

    private final GalmaetgilApiClient galmaetgilApiClient;
    private final CourseRepository courseRepository;
    private final CourseTrackRepository courseTrackRepository;
    private final CourseFavoriteRepository courseFavoriteRepository;
    private final ObjectMapper objectMapper;

    // 목록: 지도에 전체 경로를 그리도록 원본 좌표를 그대로 담아 반환 (상세 메타 없음)
    // userId가 있으면(로그인 상태) 즐겨찾기 여부를 함께 표시, 없으면 전부 false
    @Transactional(readOnly = true)
    public List<CourseTrackResponse> getCourses(Long userId) {
        Map<String, List<Point>> trackMap = loadTrackMap();
        Set<String> favoriteSectionIds = userId == null
                ? Set.of()
                : courseFavoriteRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                        .map(CourseFavorite::getSectionId)
                        .collect(Collectors.toSet());
        return courseRepository.findAll().stream()
                .map(course -> CourseTrackResponse.from(course,
                        favoriteSectionIds.contains(course.getSectionId()),
                        trackMap.getOrDefault(course.getSectionId(), List.of())))
                .toList();
    }

    // 상세: 코스 정보만 반환 (경로 좌표는 목록 API의 track 사용)
    @Transactional(readOnly = true)
    public CourseDetailResponse getCourse(String sectionId) {
        Course course = courseRepository.findById(sectionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        return CourseDetailResponse.from(course);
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
