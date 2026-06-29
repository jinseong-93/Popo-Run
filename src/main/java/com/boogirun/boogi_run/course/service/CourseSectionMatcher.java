package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

// 좌표를 갈맷길 구간에 매칭한다 (구간 출발/도착점 기준 거리 임계값, 여러 구간 중복 매칭 가능).
@Component
@RequiredArgsConstructor
public class CourseSectionMatcher {

    // 구간 출발/도착점까지 거리가 이 값(m) 이내인 구간에 매칭
    private static final double MAX_DISTANCE_M = 2000;

    private final CourseTrackRepository courseTrackRepository;
    private final ObjectMapper objectMapper;

    public record SectionTrack(String section, List<Point> points) {
    }

    // 모든 구간 트랙을 메모리에 로드 (배치에서 1회 로드 후 여러 좌표 매칭에 재사용)
    public List<SectionTrack> loadSectionTracks() {
        return courseTrackRepository.findAll().stream()
                .map(t -> new SectionTrack(t.getSection(), parseTrack(t.getTrackJson())))
                .toList();
    }

    // 구간 출발/도착점이 2km 이내인 모든 구간을 반환 (중복 매칭). 없으면 빈 집합.
    public Set<String> matchingSections(List<SectionTrack> tracks, double lat, double lng) {
        Set<String> sections = new HashSet<>();
        for (SectionTrack track : tracks) {
            List<Point> points = track.points();
            if (points.isEmpty()) {
                continue;
            }
            Point start = points.get(0);
            Point end = points.get(points.size() - 1);
            double d = Math.min(
                    haversineMeters(lat, lng, start.lat(), start.lng()),
                    haversineMeters(lat, lng, end.lat(), end.lng()));
            if (d <= MAX_DISTANCE_M) {
                sections.add(track.section());
            }
        }
        return sections;
    }

    private List<Point> parseTrack(String trackJson) {
        try {
            return objectMapper.readValue(trackJson, new TypeReference<List<Point>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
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
