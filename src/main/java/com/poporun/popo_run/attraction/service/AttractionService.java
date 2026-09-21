package com.poporun.popo_run.attraction.service;

import com.poporun.popo_run.attraction.dto.AttractionApiResponse.Item;
import com.poporun.popo_run.attraction.dto.AttractionDetailResponse;
import com.poporun.popo_run.attraction.dto.AttractionResponse;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.course.dto.Point;
import com.poporun.popo_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AttractionService {

    private final AttractionApiClient attractionApiClient;
    private final CourseTrackRepository courseTrackRepository;
    private final ObjectMapper objectMapper;

    // 부산 관광지 전체 (거리 없음)
    @Transactional(readOnly = true)
    public List<AttractionResponse> getAll() {
        return attractionApiClient.busanAttractions().stream()
                .map(item -> AttractionResponse.from(item, null))
                .toList();
    }

    // 갈맷길 구간 인근 관광지 — 출발/도착점이 아니라 **경로 전체**에서 반경 안에 드는 것을 고른다.
    // 관광지는 러닝 중 지나치는 곳이라 경로 중간에 있는 게 대부분이다
    // (출발/도착점 기준으로 좁히면 부산 140곳 중 34%만 걸리고, 경로 기준이면 82%가 걸린다).
    @Transactional(readOnly = true)
    public List<AttractionResponse> getByCourse(String sectionId, int radius) {
        List<Point> track = courseTrack(sectionId);
        return attractionApiClient.busanAttractions().stream()
                .map(item -> AttractionResponse.from(item, distanceFromTrack(track, item)))
                .filter(a -> a.distanceM() != null && a.distanceM() <= radius)
                .sorted(Comparator.comparing(AttractionResponse::distanceM))
                .toList();
    }

    // 콘텐츠 상세 (공통정보 + 소개정보 병합)
    @Transactional(readOnly = true)
    public AttractionDetailResponse getDetail(String contentId) {
        Item common = attractionApiClient.detailCommon(contentId);
        if (common == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return AttractionDetailResponse.of(common, attractionApiClient.detailIntro(contentId));
    }

    // 경로의 각 좌표까지의 거리 중 최솟값(m). 좌표가 없으면 null.
    // 트랙 좌표 간격이 10m 안팎이라 점 단위 최소거리로도 선분 거리와 사실상 같다.
    private Integer distanceFromTrack(List<Point> track, Item item) {
        Double lat = parse(item.mapY());
        Double lng = parse(item.mapX());
        if (lat == null || lng == null) {
            return null;
        }
        int nearest = Integer.MAX_VALUE;
        for (Point p : track) {
            nearest = Math.min(nearest, haversineMeters(p.lat(), p.lng(), lat, lng));
        }
        return nearest;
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
