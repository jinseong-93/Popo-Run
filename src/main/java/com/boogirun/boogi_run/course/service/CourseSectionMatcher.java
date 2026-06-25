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

import java.util.List;

// 좌표를 가장 가까운 갈맷길 구간에 매칭한다 (코스 경로 전체 최근접 + 거리 임계값).
@Component
@RequiredArgsConstructor
public class CourseSectionMatcher {

    // 코스 경로(트랙)의 최근접 점까지 거리가 이 값(m) 이내일 때만 해당 구간으로 인정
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

    // 코스 경로 전체에서 2km 이내 중 가장 가까운 구간을 반환, 없으면 null
    public String nearestSection(List<SectionTrack> tracks, double lat, double lng) {
        String best = null;
        double bestDist = MAX_DISTANCE_M;
        for (SectionTrack track : tracks) {
            for (Point p : track.points()) {
                double d = haversineMeters(lat, lng, p.lat(), p.lng());
                if (d <= bestDist) {
                    bestDist = d;
                    best = track.section();
                }
            }
        }
        return best;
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
