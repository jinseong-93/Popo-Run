package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.CourseResponse;
import com.boogirun.boogi_run.course.dto.GalmaetgilApiResponse.Item;
import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CourseService {

    // 지도 표시용으로 구간당 좌표를 이 개수까지 솎음 (정밀 좌표는 GET /courses/track)
    private static final int SIMPLIFY_TARGET = 200;

    private final GalmaetgilApiClient galmaetgilApiClient;
    private final CourseTrackRepository courseTrackRepository;
    private final TrackSimplifier trackSimplifier;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<CourseResponse> getCourses() {
        Map<String, List<Point>> trackMap = loadTrackMap();
        return galmaetgilApiClient.getCourses().stream()
                .map(item -> {
                    String sectionId = item.title().split(" ")[0];  // "1-1 구간" → "1-1"
                    List<Point> full = trackMap.getOrDefault(sectionId, List.of());
                    return CourseResponse.from(item, sectionId, trackSimplifier.simplify(full, SIMPLIFY_TARGET));
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourse(String sectionId) {
        // 갈맷길 API는 단일 조회를 제공하지 않으므로 코스 정보는 전체에서 추리고,
        // 좌표(트랙)는 sectionId로 DB에서 해당 구간만 조회한다.
        Item item = galmaetgilApiClient.getCourses().stream()
                .filter(it -> it.title().split(" ")[0].equals(sectionId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        List<Point> full = courseTrackRepository.findById(sectionId)
                .map(track -> parseTrack(track.getTrackJson()))
                .orElse(List.of());
        return CourseResponse.from(item, sectionId, trackSimplifier.simplify(full, SIMPLIFY_TARGET));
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
