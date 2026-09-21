package com.poporun.popo_run.course.service;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.course.dto.CourseDetailResponse;
import com.poporun.popo_run.course.dto.CourseTrackResponse;
import com.poporun.popo_run.course.dto.GalmaetgilApiResponse.Item;
import com.poporun.popo_run.course.dto.Point;
import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.course.entity.CourseTrack;
import com.poporun.popo_run.course.repository.CourseRepository;
import com.poporun.popo_run.course.repository.CourseTrackRepository;
import com.poporun.popo_run.favorite.entity.CourseFavorite;
import com.poporun.popo_run.favorite.repository.CourseFavoriteRepository;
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

    // 실기기 테스트용 코스의 sectionId 접두사 (예: T-1 거여동 위례둘레).
    // 갈맷길 공공데이터에 없는 코스라 일일 갱신 때 지워지지 않도록 구분한다.
    // ⚠️ 제출 전 제거 대상 — scripts/test-course.sql 참고
    private static final String TEST_COURSE_PREFIX = "T-";

    // 예상 소요시간 계산 기준 페이스 (분/km). 일반인 조깅 = 시속 8km.
    // 갈맷길 routeDetail의 시간은 도보 기준(≈20분/km)이라 러닝 앱 기준으로 다시 계산한다.
    private static final double PACE_MINUTES_PER_KM = 7.5;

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
        return courseRepository.findByEnabledTrue().stream()
                .map(course -> {
                    List<Point> track = trackMap.getOrDefault(course.getSectionId(), List.of());
                    double km = distanceKm(track);
                    return CourseTrackResponse.from(course,
                            favoriteSectionIds.contains(course.getSectionId()),
                            km, estimatedMinutes(km),
                            track);
                })
                .toList();
    }

    // 상세: 코스 정보만 반환 (경로 좌표는 목록 API의 track 사용)
    @Transactional(readOnly = true)
    public CourseDetailResponse getCourse(String sectionId) {
        Course course = courseRepository.findById(sectionId)
                .filter(Course::isEnabled)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        List<Point> track = courseTrackRepository.findById(sectionId)
                .map(t -> parseTrack(t.getTrackJson()))
                .orElse(List.of());
        double km = distanceKm(track);
        return CourseDetailResponse.from(course, km, estimatedMinutes(km));
    }

    // 외부 API에서 코스 정보를 받아 DB를 통째로 갱신 (배치/기동 시 호출)
    @Transactional
    public void refreshCourses() {
        List<Item> items = galmaetgilApiClient.getCourses();
        if (items == null || items.isEmpty()) {
            log.warn("코스 데이터가 비어 갱신을 건너뜀 (기존 데이터 유지)");
            return;
        }
        // 테스트 코스(T-)는 갈맷길 API 응답에 없으므로 통째로 지우면 매일 05시에 사라진다.
        // ⚠️ 실기기 테스트용 임시 조치 — 제출 전 테스트 코스와 함께 제거한다.
        courseRepository.deleteBySectionIdNotLike(TEST_COURSE_PREFIX + "%");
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

    // 경로 좌표를 이어 붙여 총 거리를 구한다 (km, 소수 둘째 자리).
    // 갈맷길 routeDetail의 구간별 거리는 공공데이터 반올림값이라 합계가 실측과 최대 2km 어긋나고,
    // 테스트 코스에는 아예 없어서, 좌표에서 직접 계산해 모든 코스를 같은 기준으로 맞춘다.
    private double distanceKm(List<Point> track) {
        double meters = 0;
        for (int i = 1; i < track.size(); i++) {
            Point prev = track.get(i - 1);
            Point curr = track.get(i);
            meters += haversineMeters(prev.lat(), prev.lng(), curr.lat(), curr.lng());
        }
        return Math.round(meters / 10) / 100.0;
    }

    private int estimatedMinutes(double distanceKm) {
        return (int) Math.round(distanceKm * PACE_MINUTES_PER_KM);
    }

    private double haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
