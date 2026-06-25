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
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class WellnessService {

    // 러닝 회복에 적합한 테마만 노출: 온천/사우나/스파, 찜질방, 한방 체험
    private static final Set<String> RECOVERY_THEMES = Set.of("EX050100", "EX050200", "EX050300");

    private final WellnessApiClient wellnessApiClient;
    private final CourseTrackRepository courseTrackRepository;
    private final ObjectMapper objectMapper;

    // 갈맷길 구간 종료 지점 기준 인근 회복 스팟 (거리순). 반경 내 없으면 부산 전역으로 폴백.
    @Transactional(readOnly = true)
    public List<WellnessResponse> getByCourse(String sectionId, int radius) {
        Point end = courseEndPoint(sectionId);
        List<WellnessResponse> nearby = toRecoveryResponses(
                wellnessApiClient.locationBased(end.lat(), end.lng(), radius), end);
        if (!nearby.isEmpty()) {
            return nearby;
        }
        // 반경 내 회복 스팟이 없으면 부산 전역에서 가까운 순으로 안내
        return toRecoveryResponses(wellnessApiClient.busanAll(), end);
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

    private List<WellnessResponse> toRecoveryResponses(List<Item> items, Point anchor) {
        return items.stream()
                .filter(i -> RECOVERY_THEMES.contains(i.wellnessThemaCd()))
                .map(i -> WellnessResponse.from(i, distanceFrom(anchor, i)))
                .sorted(Comparator.comparing(WellnessResponse::distanceM,
                        Comparator.nullsLast(Integer::compareTo)))
                .toList();
    }

    private Point courseEndPoint(String sectionId) {
        List<Point> points = courseTrackRepository.findById(sectionId)
                .map(track -> parseTrack(track.getTrackJson()))
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        if (points.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        return points.get(points.size() - 1);
    }

    private List<Point> parseTrack(String trackJson) {
        try {
            return objectMapper.readValue(trackJson, new TypeReference<List<Point>>() {});
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }

    // anchor(코스 종료점)와 웰니스 항목 좌표 사이 거리(m). 좌표 없으면 null.
    private Integer distanceFrom(Point anchor, Item item) {
        Double lat = parse(item.mapY());
        Double lng = parse(item.mapX());
        if (lat == null || lng == null) {
            return null;
        }
        return haversineMeters(anchor.lat(), anchor.lng(), lat, lng);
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
