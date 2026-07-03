package com.boogirun.boogi_run.wellness.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.boogirun.boogi_run.wellness.dto.WellnessApiResponse.Item;
import com.boogirun.boogi_run.wellness.dto.WellnessDetailResponse;
import com.boogirun.boogi_run.wellness.dto.WellnessResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class WellnessService {

    private final WellnessApiClient wellnessApiClient;
    private final CourseTrackRepository courseTrackRepository;
    private final ObjectMapper objectMapper;

    // 갈맷길 구간 출발/종료 지점 양쪽 기준 인근 웰니스 스팟 (전체 테마, 가까운 쪽 거리순). 반경 내 없으면 부산 전역으로 폴백.
    // 러너가 구간을 어느 방향으로 뛰든 커버하기 위해 양끝 모두에서 조회한다 (편의시설/주차장과 동일한 이유).
    @Transactional(readOnly = true)
    public List<WellnessResponse> getByCourse(String sectionId, int radius) {
        List<Point> track = courseTrack(sectionId);
        Point start = track.get(0);
        Point end = track.get(track.size() - 1);

        List<Item> nearby = merge(
                wellnessApiClient.locationBased(start.lat(), start.lng(), radius),
                wellnessApiClient.locationBased(end.lat(), end.lng(), radius));
        if (!nearby.isEmpty()) {
            return toResponses(nearby, start, end);
        }
        // 양쪽 반경 내 결과가 없으면 부산 전역에서 가까운 순으로 안내
        return toResponses(wellnessApiClient.busanAll(), start, end);
    }

    // 출발/종료 조회 결과에 겹치는 항목이 있을 수 있어 contentId 기준으로 중복 제거
    private List<Item> merge(List<Item> fromStart, List<Item> fromEnd) {
        Map<String, Item> byId = new LinkedHashMap<>();
        fromStart.forEach(item -> byId.put(item.contentId(), item));
        fromEnd.forEach(item -> byId.putIfAbsent(item.contentId(), item));
        return List.copyOf(byId.values());
    }

    // 콘텐츠 상세 (공통정보 + 소개정보 병합)
    @Transactional(readOnly = true)
    public WellnessDetailResponse getDetail(String contentId) {
        Item common = wellnessApiClient.detailCommon(contentId);
        if (common == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        Item intro = StringUtils.hasText(common.contentTypeId())
                ? wellnessApiClient.detailIntro(contentId, common.contentTypeId())
                : null;
        return WellnessDetailResponse.of(common, intro);
    }

    private List<WellnessResponse> toResponses(List<Item> items, Point start, Point end) {
        return items.stream()
                .map(i -> WellnessResponse.from(i, nearestDistance(start, end, i)))
                .sorted(Comparator.comparing(WellnessResponse::distanceM,
                        Comparator.nullsLast(Integer::compareTo)))
                .toList();
    }

    private List<Point> courseTrack(String sectionId) {
        List<Point> points = courseTrackRepository.findById(sectionId)
                .map(track -> parseTrack(track.getTrackJson()))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (points.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return points;
    }

    private List<Point> parseTrack(String trackJson) {
        try {
            return objectMapper.readValue(trackJson, new TypeReference<List<Point>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }

    // 출발/종료 지점 중 더 가까운 쪽까지의 거리(m). 좌표 없으면 null.
    private Integer nearestDistance(Point start, Point end, Item item) {
        Double lat = parse(item.mapY());
        Double lng = parse(item.mapX());
        if (lat == null || lng == null) {
            return null;
        }
        int distStart = haversineMeters(start.lat(), start.lng(), lat, lng);
        int distEnd = haversineMeters(end.lat(), end.lng(), lat, lng);
        return Math.min(distStart, distEnd);
    }

    private Double parse(String v) {
        if (!StringUtils.hasText(v)) {
            return null;
        }
        try {
            return Double.parseDouble(v.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private int haversineMeters(double lat1, double lng1, double lat2, double lng2) {
        double r = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return (int) Math.round(r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
    }
}
