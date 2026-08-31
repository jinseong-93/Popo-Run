package com.poporun.popo_run.stamp.service;

import com.poporun.popo_run.course.entity.Course;
import com.poporun.popo_run.course.repository.CourseRepository;
import com.poporun.popo_run.notification.service.NotificationService;
import com.poporun.popo_run.stamp.dto.StampResponse;
import com.poporun.popo_run.stamp.entity.Stamp;
import com.poporun.popo_run.stamp.entity.StampType;
import com.poporun.popo_run.stamp.entity.UserStamp;
import com.poporun.popo_run.stamp.repository.StampRepository;
import com.poporun.popo_run.stamp.repository.UserStampRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StampServiceTest {

    @Mock
    private StampRepository stampRepository;

    @Mock
    private UserStampRepository userStampRepository;

    @Mock
    private CourseRepository courseRepository;

    @Mock
    private NotificationService notificationService;

    private StampService stampService;

    @BeforeEach
    void setUp() {
        stampService = new StampService(stampRepository, userStampRepository,
                courseRepository, notificationService);
    }

    private Course course(String sectionId) {
        return Course.builder()
                .sectionId(sectionId)
                .courseName(sectionId.substring(0, 1) + "코스")
                .sectionName(sectionId + " 구간")
                .build();
    }

    private Stamp completionStamp(long id, String sectionId) {
        Stamp stamp = Stamp.builder()
                .code(Stamp.completionCode(sectionId))
                .type(StampType.COMPLETION)
                .sectionId(sectionId)
                .name(sectionId + " 구간 완주")
                .build();
        ReflectionTestUtils.setField(stamp, "id", id);
        return stamp;
    }

    // ── 마스터 동기화 ────────────────────────────────────────

    @Test
    void 코스마다_완주_스탬프를_만든다() {
        when(stampRepository.findByType(StampType.COMPLETION)).thenReturn(List.of());
        when(courseRepository.findAll()).thenReturn(List.of(course("1-1"), course("2-2")));

        stampService.syncCompletionStamps();

        ArgumentCaptor<List<Stamp>> captor = ArgumentCaptor.forClass(List.class);
        verify(stampRepository).saveAll(captor.capture());
        List<Stamp> created = captor.getValue();
        assertEquals(2, created.size());
        assertEquals("COMPLETION:1-1", created.get(0).getCode());
        assertEquals("1-1 구간 완주", created.get(0).getName());
        assertEquals(StampType.COMPLETION, created.get(0).getType());
    }

    // 배치가 매일 도는 데다 기동 시에도 불리므로, 다시 돌려도 행이 늘면 안 된다
    @Test
    void 이미_있는_구간은_다시_만들지_않는다() {
        when(stampRepository.findByType(StampType.COMPLETION))
                .thenReturn(List.of(completionStamp(1L, "1-1")));
        when(courseRepository.findAll()).thenReturn(List.of(course("1-1")));

        stampService.syncCompletionStamps();

        verify(stampRepository, never()).saveAll(any());
    }

    @Test
    void 코스가_늘면_모자란_것만_만든다() {
        when(stampRepository.findByType(StampType.COMPLETION))
                .thenReturn(List.of(completionStamp(1L, "1-1")));
        when(courseRepository.findAll()).thenReturn(List.of(course("1-1"), course("3-3")));

        stampService.syncCompletionStamps();

        ArgumentCaptor<List<Stamp>> captor = ArgumentCaptor.forClass(List.class);
        verify(stampRepository).saveAll(captor.capture());
        assertEquals(1, captor.getValue().size());
        assertEquals("COMPLETION:3-3", captor.getValue().get(0).getCode());
    }

    // ── 지급 ─────────────────────────────────────────────────

    @Test
    void 완주하면_스탬프를_주고_알림을_만들고_획득분을_반환한다() {
        when(stampRepository.findByCode("COMPLETION:2-2"))
                .thenReturn(Optional.of(completionStamp(5L, "2-2")));
        when(userStampRepository.existsByUserIdAndStampId(1L, 5L)).thenReturn(false);
        when(userStampRepository.save(any(UserStamp.class))).thenAnswer(inv -> inv.getArgument(0));

        List<StampResponse> awarded = stampService.awardForRun(1L, "2-2", 42L);

        ArgumentCaptor<UserStamp> captor = ArgumentCaptor.forClass(UserStamp.class);
        verify(userStampRepository).save(captor.capture());
        assertEquals(1L, captor.getValue().getUserId());
        assertEquals(5L, captor.getValue().getStampId());
        assertEquals(42L, captor.getValue().getRunId());
        verify(notificationService).notifyStamp(1L, "2-2 구간 완주");

        assertEquals(1, awarded.size());
        assertEquals(5L, awarded.get(0).stampId());
        assertEquals("2-2 구간 완주", awarded.get(0).name());
        assertTrue(awarded.get(0).acquired());
    }

    // 같은 구간을 두 번 완주해도 스탬프는 하나다. 두 번째부터는 응답에도 담기지 않는다
    // — 완료 화면은 "방금 딴 것"만 보여주고, 보유 목록은 스탬프북에서 본다.
    @Test
    void 이미_가진_스탬프는_다시_주지도_반환하지도_않는다() {
        when(stampRepository.findByCode("COMPLETION:2-2"))
                .thenReturn(Optional.of(completionStamp(5L, "2-2")));
        when(userStampRepository.existsByUserIdAndStampId(1L, 5L)).thenReturn(true);

        List<StampResponse> awarded = stampService.awardForRun(1L, "2-2", 42L);

        assertTrue(awarded.isEmpty());
        verify(userStampRepository, never()).save(any());
        verify(notificationService, never()).notifyStamp(anyLong(), anyString());
    }

    // 마스터 동기화 전에 완주가 들어와도 러닝 저장까지 실패시키지는 않는다
    @Test
    void 스탬프_마스터가_없으면_조용히_넘어간다() {
        when(stampRepository.findByCode("COMPLETION:9-9")).thenReturn(Optional.empty());

        List<StampResponse> awarded = stampService.awardForRun(1L, "9-9", 42L);

        assertTrue(awarded.isEmpty());
        verify(userStampRepository, never()).save(any());
        verify(notificationService, never()).notifyStamp(anyLong(), anyString());
    }

    // ── 조회 ─────────────────────────────────────────────────

    // 스탬프북은 아직 못 딴 자리도 보여줘야 하므로 미획득도 함께 내려준다
    @Test
    void 스탬프북은_미획득_스탬프도_포함한다() {
        Stamp owned = completionStamp(1L, "1-1");
        Stamp notOwned = completionStamp(2L, "2-2");
        when(stampRepository.findAllByOrderByTypeAscSectionIdAsc()).thenReturn(List.of(owned, notOwned));
        when(userStampRepository.findByUserId(1L)).thenReturn(List.of(
                UserStamp.builder().userId(1L).stampId(1L).runId(42L).build()));

        List<StampResponse> stamps = stampService.getMyStamps(1L);

        assertEquals(2, stamps.size());
        assertTrue(stamps.get(0).acquired());
        assertEquals("1-1", stamps.get(0).sectionId());
        assertFalse(stamps.get(1).acquired());
        assertNull(stamps.get(1).acquiredAt());
    }
}
