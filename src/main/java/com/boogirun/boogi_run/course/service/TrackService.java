package com.boogirun.boogi_run.course.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.course.dto.Point;
import com.boogirun.boogi_run.course.dto.TrackResponse;
import com.boogirun.boogi_run.course.entity.CourseTrack;
import com.boogirun.boogi_run.course.repository.CourseTrackRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TrackService {

    private final CourseTrackRepository courseTrackRepository;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public TrackResponse getTrack(String section) {
        CourseTrack track = courseTrackRepository.findById(section)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        try {
            List<Point> points = objectMapper.readValue(
                    track.getTrackJson(), new TypeReference<List<Point>>() {});
            return new TrackResponse(section, track.getPointCount(), points);
        } catch (JsonProcessingException e) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }
}
