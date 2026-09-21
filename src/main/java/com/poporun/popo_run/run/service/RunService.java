package com.poporun.popo_run.run.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.course.repository.CourseRepository;
import com.poporun.popo_run.run.RunPeriod;
import com.poporun.popo_run.run.dto.RunCreateRequest;
import com.poporun.popo_run.run.dto.RunCreateResponse;
import com.poporun.popo_run.run.dto.RunDetailResponse;
import com.poporun.popo_run.run.dto.RunPageResponse;
import com.poporun.popo_run.run.dto.RunResponse;
import com.poporun.popo_run.run.dto.RunTotals;
import com.poporun.popo_run.run.dto.TrackPoint;
import com.poporun.popo_run.run.entity.RunningRecord;
import com.poporun.popo_run.run.repository.RunningRecordRepository;
import com.poporun.popo_run.stamp.dto.StampResponse;
import com.poporun.popo_run.stamp.service.StampService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RunService {

    private final RunningRecordRepository runningRecordRepository;
    private final CourseRepository courseRepository;
    private final StampService stampService;
    private final ObjectMapper objectMapper;

    // 기록 저장 — sectionId가 있으면 구간 존재 검증(없으면 404), 없으면 자유 러닝.
    // 요약 수치는 앱이 가진 값으로 그리므로 되돌려주지 않고, 기록의 키(runId)와
    // 이 러닝으로 새로 딴 스탬프만 반환한다.
    @Transactional
    public RunCreateResponse createRun(Long userId, RunCreateRequest request) {
        Course course = findCourse(request.sectionId());
        List<TrackPoint> track = request.track();
        boolean completed = Boolean.TRUE.equals(request.completed());
        RunningRecord saved = runningRecordRepository.save(RunningRecord.builder()
                .userId(userId)
                .sectionId(course == null ? null : course.getSectionId())
                .startedAt(request.startedAt())
                .endedAt(request.endedAt())
                .distanceMeters(request.distanceMeters())
                .durationSeconds(request.durationSeconds())
                .cadenceSpm(request.cadenceSpm())
                .splitPacesJson(toJson(request.splitPaces()))
                .completed(completed)
                .pointCount(track == null ? 0 : track.size())
                .trackJson(toJson(track))
                .build());
        // 구간을 완주했다면 완주 스탬프를 지급한다(재완주면 횟수가 올라간다). 자유 러닝은 대상이 아니다.
        List<StampResponse> acquiredStamps = (completed && course != null)
                ? stampService.awardForRun(userId, course.getSectionId(), saved.getId())
                : List.of();
        return new RunCreateResponse(saved.getId(), acquiredStamps);
    }

    // 내 기록 목록 (최신 시작 시각순, 경로 좌표 제외) — 기간 필터 + 커서 기반 무한 스크롤.
    // size+1건을 가져와 hasNext를 판단하고 초과분은 잘라낸다 (별도 count 쿼리를 피하기 위함).
    @Transactional(readOnly = true)
    public RunPageResponse getRuns(Long userId, String period, Long cursor, int size) {
        RunPeriod range = RunPeriod.parse(period);
        RunningRecord cursorRecord = (cursor == null) ? null : findMyRecord(userId, cursor);
        List<RunningRecord> found = runningRecordRepository.findPage(
                userId,
                range == null ? null : range.from(),
                range == null ? null : range.toExclusive(),
                cursorRecord == null ? null : cursorRecord.getStartedAt(),
                cursor,
                PageRequest.of(0, size + 1));

        boolean hasNext = found.size() > size;
        List<RunningRecord> records = found.stream().limit(size).toList();
        List<String> sectionIds = records.stream()
                .map(RunningRecord::getSectionId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<String, Course> courses = courseRepository.findAllById(sectionIds).stream()
                .collect(Collectors.toMap(Course::getSectionId, Function.identity()));
        List<RunResponse> page = records.stream()
                .map(record -> RunResponse.of(record,
                        record.getSectionId() == null ? null : courses.get(record.getSectionId())))
                .toList();
        RunTotals totals = runningRecordRepository.findTotals(userId,
                range == null ? null : range.from(),
                range == null ? null : range.toExclusive());
        return RunPageResponse.of(page, hasNext, totals);
    }

    // 기록 상세 (경로 좌표 포함) — 내 기록이 아니면 404 (존재 여부 노출 방지)
    @Transactional(readOnly = true)
    public RunDetailResponse getRun(Long userId, Long runId) {
        RunningRecord record = findMyRecord(userId, runId);
        Course course = record.getSectionId() == null
                ? null
                : courseRepository.findById(record.getSectionId()).orElse(null);
        return RunDetailResponse.of(record, course,
                splitPacesFromJson(record.getSplitPacesJson()), fromJson(record.getTrackJson()));
    }

    // 기록 삭제 — 내 기록이 아니거나 없으면 404
    @Transactional
    public void deleteRun(Long userId, Long runId) {
        runningRecordRepository.delete(findMyRecord(userId, runId));
    }

    private RunningRecord findMyRecord(Long userId, Long runId) {
        return runningRecordRepository.findByIdAndUserId(runId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private Course findCourse(String sectionId) {
        if (sectionId == null || sectionId.isBlank()) {
            return null;
        }
        return courseRepository.findById(sectionId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    private String toJson(List<?> values) {
        if (values == null || values.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(values);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("러닝 기록 JSON 직렬화 실패", e);
        }
    }

    // 안 보낸 경우(null)와 1km를 못 채운 경우(빈 배열)는 뜻이 달라, 없으면 빈 배열이 아니라 null로 둔다
    private List<Integer> splitPacesFromJson(String splitPacesJson) {
        if (splitPacesJson == null) {
            return null;
        }
        try {
            return objectMapper.readValue(splitPacesJson, new TypeReference<List<Integer>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("km별 페이스 역직렬화 실패", e);
        }
    }

    private List<TrackPoint> fromJson(String trackJson) {
        if (trackJson == null) {
            return List.of();
        }
        try {
            return objectMapper.readValue(trackJson, new TypeReference<List<TrackPoint>>() {});
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("경로 좌표 역직렬화 실패", e);
        }
    }
}
