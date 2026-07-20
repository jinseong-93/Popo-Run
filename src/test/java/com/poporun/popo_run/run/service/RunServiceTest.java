package com.poporun.popo_run.run.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.course.repository.CourseRepository;
import com.poporun.popo_run.run.dto.RunCreateRequest;
import com.poporun.popo_run.run.dto.RunDetailResponse;
import com.poporun.popo_run.run.dto.RunResponse;
import com.poporun.popo_run.run.dto.TrackPoint;
import com.poporun.popo_run.run.entity.RunningRecord;
import com.poporun.popo_run.run.repository.RunningRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RunServiceTest {

    @Mock
    private RunningRecordRepository runningRecordRepository;

    @Mock
    private CourseRepository courseRepository;

    private RunService runService;

    private static final LocalDateTime STARTED = LocalDateTime.of(2026, 7, 20, 7, 30);
    private static final LocalDateTime ENDED = LocalDateTime.of(2026, 7, 20, 8, 10);

    @BeforeEach
    void setUp() {
        runService = new RunService(runningRecordRepository, courseRepository, new ObjectMapper());
    }

    private Course course(String sectionId) {
        return Course.builder()
                .sectionId(sectionId)
                .courseName("2코스")
                .sectionName(sectionId + " 구간")
                .build();
    }

    private RunCreateRequest request(String sectionId, List<TrackPoint> track) {
        return new RunCreateRequest(sectionId, STARTED, ENDED, 5200, 2130, track);
    }

    private RunningRecord record(Long userId, String sectionId, String trackJson) {
        return RunningRecord.builder()
                .userId(userId)
                .sectionId(sectionId)
                .startedAt(STARTED)
                .endedAt(ENDED)
                .distanceMeters(5200)
                .durationSeconds(2130)
                .pointCount(trackJson == null ? 0 : 2)
                .trackJson(trackJson)
                .build();
    }

    @Test
    void 구간_러닝_기록을_저장하면_코스_정보와_페이스가_응답에_포함된다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        when(runningRecordRepository.save(any(RunningRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        RunResponse response = runService.createRun(1L, request("2-2", null));

        assertEquals("2-2", response.course().sectionId());
        assertEquals("2코스", response.course().courseName());
        // 2130초 / 5.2km = 409.6... → 반올림 410초/km
        assertEquals(410, response.paceSecondsPerKm());
        assertEquals(0, response.pointCount());
    }

    @Test
    void 자유_러닝은_구간_없이_저장되고_코스는_null이다() {
        when(runningRecordRepository.save(any(RunningRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        RunResponse response = runService.createRun(1L, request(null, null));

        assertNull(response.course());
        verify(courseRepository, never()).findById(any());
        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertNull(captor.getValue().getSectionId());
    }

    @Test
    void 없는_구간이면_NOT_FOUND_예외가_발생한다() {
        when(courseRepository.findById("9-9")).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> runService.createRun(1L, request("9-9", null)));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
        verify(runningRecordRepository, never()).save(any());
    }

    @Test
    void 경로를_보내면_JSON으로_저장되고_pointCount가_설정된다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        when(runningRecordRepository.save(any(RunningRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        List<TrackPoint> track = List.of(new TrackPoint(35.1537, 129.1185), new TrackPoint(35.1540, 129.1190));

        RunResponse response = runService.createRun(1L, request("2-2", track));

        assertEquals(2, response.pointCount());
        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertTrue(captor.getValue().getTrackJson().contains("35.1537"));
    }

    @Test
    void 거리가_0이면_페이스는_null이다() {
        when(runningRecordRepository.save(any(RunningRecord.class))).thenAnswer(inv -> inv.getArgument(0));

        RunResponse response = runService.createRun(1L,
                new RunCreateRequest(null, STARTED, ENDED, 0, 600, null));

        assertNull(response.paceSecondsPerKm());
    }

    @Test
    void 내_기록_목록을_코스_정보와_함께_최신순으로_반환한다() {
        when(runningRecordRepository.findByUserIdOrderByStartedAtDesc(1L))
                .thenReturn(List.of(record(1L, "2-2", null), record(1L, null, null)));
        when(courseRepository.findAllById(List.of("2-2"))).thenReturn(List.of(course("2-2")));

        List<RunResponse> responses = runService.getRuns(1L);

        assertEquals(2, responses.size());
        assertEquals("2-2", responses.get(0).course().sectionId());
        assertNull(responses.get(1).course());
    }

    @Test
    void 기록_상세는_경로_좌표를_포함한다() {
        RunningRecord record = record(1L, "2-2", "[{\"lat\":35.1537,\"lng\":129.1185},{\"lat\":35.154,\"lng\":129.119}]");
        when(runningRecordRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(record));
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));

        RunDetailResponse response = runService.getRun(1L, 10L);

        assertEquals(2, response.track().size());
        assertEquals(35.1537, response.track().get(0).lat());
        assertEquals("2-2", response.course().sectionId());
    }

    @Test
    void 경로_없이_저장된_기록의_상세는_빈_배열을_반환한다() {
        when(runningRecordRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(record(1L, null, null)));

        RunDetailResponse response = runService.getRun(1L, 10L);

        assertEquals(0, response.track().size());
        assertNull(response.course());
    }

    @Test
    void 남의_기록이거나_없는_기록_조회는_NOT_FOUND_예외가_발생한다() {
        when(runningRecordRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class, () -> runService.getRun(1L, 99L));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 기록을_삭제한다() {
        RunningRecord record = record(1L, "2-2", null);
        when(runningRecordRepository.findByIdAndUserId(10L, 1L)).thenReturn(Optional.of(record));

        runService.deleteRun(1L, 10L);

        verify(runningRecordRepository).delete(record);
    }

    @Test
    void 남의_기록이거나_없는_기록_삭제는_NOT_FOUND_예외가_발생한다() {
        when(runningRecordRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class, () -> runService.deleteRun(1L, 99L));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
        verify(runningRecordRepository, never()).delete(any(RunningRecord.class));
    }
}
