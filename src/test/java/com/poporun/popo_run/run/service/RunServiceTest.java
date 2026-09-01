package com.poporun.popo_run.run.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.course.repository.CourseRepository;
import com.poporun.popo_run.run.dto.RunCreateRequest;
import com.poporun.popo_run.run.dto.RunCreateResponse;
import com.poporun.popo_run.run.dto.RunDetailResponse;
import com.poporun.popo_run.run.dto.RunPageResponse;
import com.poporun.popo_run.run.dto.RunTotals;
import com.poporun.popo_run.run.dto.RunResponse;
import com.poporun.popo_run.run.dto.TrackPoint;
import com.poporun.popo_run.run.entity.RunningRecord;
import com.poporun.popo_run.run.repository.RunningRecordRepository;
import com.poporun.popo_run.stamp.dto.StampResponse;
import com.poporun.popo_run.stamp.entity.StampType;
import com.poporun.popo_run.stamp.service.StampService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RunServiceTest {

    @Mock
    private RunningRecordRepository runningRecordRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private StampService stampService;

    private RunService runService;

    private static final LocalDateTime STARTED = LocalDateTime.of(2026, 7, 20, 7, 30);
    private static final LocalDateTime ENDED = LocalDateTime.of(2026, 7, 20, 8, 10);

    @BeforeEach
    void setUp() {
        runService = new RunService(runningRecordRepository, courseRepository, stampService, new ObjectMapper());
    }

    private Course course(String sectionId) {
        return Course.builder()
                .sectionId(sectionId)
                .courseName("2코스")
                .sectionName(sectionId + " 구간")
                .build();
    }

    private RunCreateRequest request(String sectionId, List<TrackPoint> track) {
        return request(sectionId, track, null);
    }

    private RunCreateRequest request(String sectionId, List<TrackPoint> track, Integer cadenceSpm) {
        return request(sectionId, track, cadenceSpm, null);
    }

    private RunCreateRequest request(String sectionId, List<TrackPoint> track,
                                     Integer cadenceSpm, List<Integer> splitPaces) {
        return new RunCreateRequest(sectionId, STARTED, ENDED, 5200, 2130, cadenceSpm, splitPaces, null, track);
    }

    private RunCreateRequest completedRequest(String sectionId) {
        return new RunCreateRequest(sectionId, STARTED, ENDED, 5200, 2130, null, null, true, null);
    }

    private RunningRecord record(Long userId, String sectionId, String trackJson) {
        return record(userId, sectionId, trackJson, null);
    }

    private RunningRecord record(Long userId, String sectionId, String trackJson, Integer cadenceSpm) {
        return record(userId, sectionId, trackJson, cadenceSpm, null);
    }

    private RunningRecord record(Long userId, String sectionId, String trackJson,
                                 Integer cadenceSpm, String splitPacesJson) {
        return RunningRecord.builder()
                .cadenceSpm(cadenceSpm)
                .splitPacesJson(splitPacesJson)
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

    private RunningRecord recordWithId(Long userId, Long id) {
        RunningRecord record = record(userId, null, null);
        ReflectionTestUtils.setField(record, "id", id);
        return record;
    }

    // save가 DB에서 id를 채워 반환하는 상황을 재현 (기록 엔티티의 id는 생성 전략이라 리플렉션으로 주입)
    // 목록 조회는 페이지와 별개로 기간 전체 집계를 한 번 더 조회한다
    private void stubTotals(long count, long meters) {
        when(runningRecordRepository.findTotals(eq(1L), any(), any()))
                .thenReturn(new RunTotals(count, meters));
    }

    private void stubSaveReturnsId(long id) {
        when(runningRecordRepository.save(any(RunningRecord.class))).thenAnswer(inv -> {
            RunningRecord saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", id);
            return saved;
        });
    }

    @Test
    void 구간_러닝_기록을_저장하고_runId를_반환한다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(42L);

        RunCreateResponse response = runService.createRun(1L, request("2-2", null));

        assertEquals(42L, response.runId());
        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        RunningRecord saved = captor.getValue();
        assertEquals(1L, saved.getUserId());
        assertEquals("2-2", saved.getSectionId());
        assertEquals(5200, saved.getDistanceMeters());
        assertEquals(0, saved.getPointCount());
    }

    @Test
    void 완주로_저장하면_스탬프를_지급하고_응답에_담는다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(42L);
        StampResponse stamp = new StampResponse(5L, StampType.COMPLETION, "2-2",
                "2-2 구간 완주", "2코스", null, true, 1, LocalDateTime.of(2026, 8, 31, 9, 12));
        when(stampService.awardForRun(1L, "2-2", 42L)).thenReturn(List.of(stamp));

        RunCreateResponse response = runService.createRun(1L, completedRequest("2-2"));

        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertTrue(captor.getValue().isCompleted());
        assertEquals(1, response.acquiredStamps().size());
        assertEquals("2-2 구간 완주", response.acquiredStamps().get(0).name());
    }

    // 재완주도 응답에 담긴다 — count가 이번 획득까지 반영된 값으로 온다
    @Test
    void 재완주하면_올라간_횟수가_응답에_담긴다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(43L);
        StampResponse stamp = new StampResponse(5L, StampType.COMPLETION, "2-2",
                "2-2 구간 완주", "2코스", null, true, 5, LocalDateTime.of(2026, 8, 31, 10, 0));
        when(stampService.awardForRun(1L, "2-2", 43L)).thenReturn(List.of(stamp));

        RunCreateResponse response = runService.createRun(1L, completedRequest("2-2"));

        assertEquals(1, response.acquiredStamps().size());
        assertEquals(5, response.acquiredStamps().get(0).count());
    }

    @Test
    void 완주가_아니면_스탬프를_지급하지_않는다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(42L);

        RunCreateResponse response = runService.createRun(1L, request("2-2", null));

        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertFalse(captor.getValue().isCompleted());
        verify(stampService, never()).awardForRun(any(), any(), any());
        assertTrue(response.acquiredStamps().isEmpty());
    }

    // 자유 러닝은 완주할 구간 자체가 없다 — completed를 보내도 무시한다
    @Test
    void 자유_러닝은_완주로_보내도_스탬프를_지급하지_않는다() {
        stubSaveReturnsId(7L);

        runService.createRun(1L, completedRequest(null));

        verify(stampService, never()).awardForRun(any(), any(), any());
    }

    @Test
    void 자유_러닝은_구간_없이_저장된다() {
        stubSaveReturnsId(7L);

        RunCreateResponse response = runService.createRun(1L, request(null, null));

        assertEquals(7L, response.runId());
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
        stubSaveReturnsId(1L);
        List<TrackPoint> track = List.of(new TrackPoint(35.1537, 129.1185), new TrackPoint(35.1540, 129.1190));

        runService.createRun(1L, request("2-2", track));

        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertEquals(2, captor.getValue().getPointCount());
        assertTrue(captor.getValue().getTrackJson().contains("35.1537"));
    }

    // 케이던스는 기기·권한에 따라 측정이 안 될 수 있어 선택 값이다 — 보내면 그대로, 없으면 null.
    @Test
    void 케이던스를_보내면_그대로_저장된다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(1L);

        runService.createRun(1L, request("2-2", null, 168));

        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertEquals(168, captor.getValue().getCadenceSpm());
    }

    @Test
    void 케이던스를_안_보내면_null로_저장된다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(1L);

        runService.createRun(1L, request("2-2", null));

        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertNull(captor.getValue().getCadenceSpm());
    }

    @Test
    void 기록_상세는_케이던스를_그대로_돌려준다() {
        when(runningRecordRepository.findByIdAndUserId(10L, 1L))
                .thenReturn(Optional.of(record(1L, null, null, 168)));

        RunDetailResponse response = runService.getRun(1L, 10L);

        assertEquals(168, response.cadenceSpm());
    }

    // 5.2km를 뛰면 온전한 1km 5개 + 자투리 0.2km 1개 = 6개. 마지막 항목도 단위는 초/km(환산값)다.
    @Test
    void km별_페이스를_보내면_JSON으로_저장된다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(1L);

        runService.createRun(1L, request("2-2", null, null, List.of(418, 405, 409, 412, 404, 410)));

        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertEquals("[418,405,409,412,404,410]", captor.getValue().getSplitPacesJson());
    }

    @Test
    void km별_페이스를_안_보내면_null로_저장된다() {
        when(courseRepository.findById("2-2")).thenReturn(Optional.of(course("2-2")));
        stubSaveReturnsId(1L);

        runService.createRun(1L, request("2-2", null));

        ArgumentCaptor<RunningRecord> captor = ArgumentCaptor.forClass(RunningRecord.class);
        verify(runningRecordRepository).save(captor.capture());
        assertNull(captor.getValue().getSplitPacesJson());
    }

    @Test
    void 기록_상세는_km별_페이스를_배열로_돌려준다() {
        when(runningRecordRepository.findByIdAndUserId(10L, 1L))
                .thenReturn(Optional.of(record(1L, null, null, null, "[418,405,409,412,404,410]")));

        RunDetailResponse response = runService.getRun(1L, 10L);

        assertEquals(List.of(418, 405, 409, 412, 404, 410), response.splitPaces());
    }

    // 안 보낸 경우(null)와 1km를 못 채운 경우(빈 배열)는 앱에서 구분해야 하므로 null을 빈 배열로 바꾸지 않는다
    @Test
    void km별_페이스가_없는_기록의_상세는_null을_반환한다() {
        when(runningRecordRepository.findByIdAndUserId(10L, 1L))
                .thenReturn(Optional.of(record(1L, null, null)));

        RunDetailResponse response = runService.getRun(1L, 10L);

        assertNull(response.splitPaces());
    }

    @Test
    void 내_기록_목록을_코스_정보와_페이스와_함께_최신순으로_반환한다() {
        RunningRecord zeroDistance = RunningRecord.builder()
                .userId(1L).startedAt(STARTED).endedAt(ENDED)
                .distanceMeters(0).durationSeconds(600).pointCount(0).build();
        when(runningRecordRepository.findPage(eq(1L), isNull(), isNull(), isNull(), isNull(), any()))
                .thenReturn(List.of(record(1L, "2-2", null), zeroDistance));
        stubTotals(2, 9300);
        when(courseRepository.findAllById(List.of("2-2"))).thenReturn(List.of(course("2-2")));

        List<RunResponse> responses = runService.getRuns(1L, null, null, 20).runs();

        assertEquals(2, responses.size());
        assertEquals("2-2", responses.get(0).course().sectionId());
        // 2130초 / 5.2km = 409.6... → 반올림 410초/km
        assertEquals(410, responses.get(0).paceSecondsPerKm());
        assertNull(responses.get(1).course());
        assertNull(responses.get(1).paceSecondsPerKm());  // 거리 0이면 페이스 계산 불가
    }

    // size+1건을 가져와 hasNext를 판단하고 초과분은 잘라낸다
    @Test
    void 목록은_size보다_많이_있으면_잘라내고_다음_커서를_준다() {
        when(runningRecordRepository.findPage(eq(1L), isNull(), isNull(), isNull(), isNull(), any()))
                .thenReturn(List.of(recordWithId(1L, 3L), recordWithId(1L, 2L), recordWithId(1L, 1L)));
        stubTotals(2, 9300);

        RunPageResponse response = runService.getRuns(1L, null, null, 2);

        assertEquals(2, response.runs().size());
        assertTrue(response.hasNext());
        assertEquals(2L, response.nextCursor());  // 잘라낸 뒤 마지막 항목의 runId
    }

    @Test
    void 마지막_페이지면_커서가_null이다() {
        when(runningRecordRepository.findPage(eq(1L), isNull(), isNull(), isNull(), isNull(), any()))
                .thenReturn(List.of(recordWithId(1L, 3L)));
        stubTotals(2, 9300);

        RunPageResponse response = runService.getRuns(1L, null, null, 20);

        assertFalse(response.hasNext());
        assertNull(response.nextCursor());
    }

    // 정렬이 시작 시각순이라 커서 기록의 시작 시각까지 함께 넘겨야 같은 시각 기록이 건너뛰이지 않는다
    @Test
    void 커서를_주면_그_기록의_시작시각과_함께_조회한다() {
        when(runningRecordRepository.findByIdAndUserId(5L, 1L))
                .thenReturn(Optional.of(recordWithId(1L, 5L)));
        when(runningRecordRepository.findPage(eq(1L), isNull(), isNull(), eq(STARTED), eq(5L), any()))
                .thenReturn(List.of());
        stubTotals(0, 0);

        RunPageResponse response = runService.getRuns(1L, null, 5L, 20);

        assertEquals(0, response.runs().size());
        verify(runningRecordRepository).findPage(eq(1L), isNull(), isNull(), eq(STARTED), eq(5L), any());
    }

    @Test
    void 남의_기록을_커서로_주면_NOT_FOUND_예외가_발생한다() {
        when(runningRecordRepository.findByIdAndUserId(99L, 1L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> runService.getRuns(1L, null, 99L, 20));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    // 앱은 연(2026)·월(202608)·기간(20260823~20260830) 세 형식으로 보낸다
    @Test
    void 월_필터는_그_달_범위로_조회한다() {
        when(runningRecordRepository.findPage(eq(1L),
                eq(LocalDateTime.of(2026, 8, 1, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0)),
                isNull(), isNull(), any()))
                .thenReturn(List.of());
        stubTotals(0, 0);

        runService.getRuns(1L, "202608", null, 20);

        verify(runningRecordRepository).findPage(eq(1L),
                eq(LocalDateTime.of(2026, 8, 1, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0)),
                isNull(), isNull(), any());
    }

    // 종료일 당일 기록이 빠지지 않도록 끝을 다음 날 0시로 잡는다
    @Test
    void 주_필터는_종료일_다음날_0시까지_조회한다() {
        when(runningRecordRepository.findPage(eq(1L),
                eq(LocalDateTime.of(2026, 8, 23, 0, 0)),
                eq(LocalDateTime.of(2026, 8, 31, 0, 0)),
                isNull(), isNull(), any()))
                .thenReturn(List.of());
        stubTotals(0, 0);

        runService.getRuns(1L, "20260823~20260830", null, 20);

        verify(runningRecordRepository).findPage(eq(1L),
                eq(LocalDateTime.of(2026, 8, 23, 0, 0)),
                eq(LocalDateTime.of(2026, 8, 31, 0, 0)),
                isNull(), isNull(), any());
    }

    // 화면 상단의 "8월 12회 · 128.4km"용 — 스크롤(페이지)과 무관하게 기간 전체를 센다
    @Test
    void 집계는_페이지_크기와_무관하게_기간_전체를_반영한다() {
        when(runningRecordRepository.findPage(eq(1L),
                eq(LocalDateTime.of(2026, 8, 1, 0, 0)),
                eq(LocalDateTime.of(2026, 9, 1, 0, 0)),
                isNull(), isNull(), any()))
                .thenReturn(List.of(recordWithId(1L, 3L), recordWithId(1L, 2L), recordWithId(1L, 1L)));
        when(runningRecordRepository.findTotals(1L,
                LocalDateTime.of(2026, 8, 1, 0, 0),
                LocalDateTime.of(2026, 9, 1, 0, 0)))
                .thenReturn(new RunTotals(35, 128400));

        RunPageResponse response = runService.getRuns(1L, "202608", null, 2);

        assertEquals(2, response.runs().size());   // 페이지는 2건만
        assertTrue(response.hasNext());
        assertEquals(35, response.totalCount());            // 집계는 기간 전체
        assertEquals(128400, response.totalDistanceMeters());
    }

    @Test
    void 기록이_없으면_집계는_0이다() {
        when(runningRecordRepository.findPage(eq(1L), isNull(), isNull(), isNull(), isNull(), any()))
                .thenReturn(List.of());
        stubTotals(0, 0);

        RunPageResponse response = runService.getRuns(1L, null, null, 20);

        assertEquals(0, response.totalCount());
        assertEquals(0, response.totalDistanceMeters());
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
