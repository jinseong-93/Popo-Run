package com.poporun.popo_run.notification.service;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.notification.dto.NotificationPageResponse;
import com.poporun.popo_run.notification.dto.NotificationResponse;
import com.poporun.popo_run.notification.entity.Notification;
import com.poporun.popo_run.notification.entity.NotificationType;
import com.poporun.popo_run.notification.push.PushSender;
import com.poporun.popo_run.notification.repository.NotificationRepository;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PushSender pushSender;

    @InjectMocks
    private NotificationService notificationService;

    private static final Long USER_ID = 1L;

    private Notification notification(Long id, Long userId) {
        Notification n = Notification.builder()
                .userId(userId)
                .type(NotificationType.NOTICE)
                .title("새 공지가 등록되었습니다")
                .body("9월 이벤트 안내")
                .targetId(3L)
                .build();
        ReflectionTestUtils.setField(n, "id", id);
        return n;
    }

    private User user(Long id) {
        User u = User.builder().kakaoId(id).nickname("러너" + id).build();
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    // ── 조회 ─────────────────────────────────────────────────

    @Test
    void 안_읽은_알림을_최신순으로_전부_반환한다() {
        when(notificationRepository.findByUserIdAndReadAtIsNullOrderByIdDesc(USER_ID))
                .thenReturn(List.of(notification(3L, USER_ID), notification(1L, USER_ID)));

        List<NotificationResponse> responses = notificationService.getUnread(USER_ID);

        assertEquals(2, responses.size());
        assertEquals(3L, responses.get(0).notificationId());
        assertFalse(responses.get(0).read());
    }

    // 홈의 빨간 점은 이 응답이 비었는지로 판단하므로, 없을 때 빈 리스트가 나와야 한다
    @Test
    void 안_읽은_알림이_없으면_빈_목록을_반환한다() {
        when(notificationRepository.findByUserIdAndReadAtIsNullOrderByIdDesc(USER_ID))
                .thenReturn(List.of());

        assertTrue(notificationService.getUnread(USER_ID).isEmpty());
    }

    // size+1건을 조회해 hasNext를 판단하고 초과분은 잘라낸다 (별도 count 쿼리 회피)
    @Test
    void 전체_조회는_요청한_개수만_주고_다음_커서를_알려준다() {
        List<Notification> found = IntStream.rangeClosed(1, 21)
                .mapToObj(i -> notification((long) (22 - i), USER_ID))
                .toList();
        when(notificationRepository.findByUserIdOrderByIdDesc(eq(USER_ID), any(Pageable.class)))
                .thenReturn(found);

        NotificationPageResponse response = notificationService.getAll(USER_ID, null, 20);

        assertEquals(20, response.notifications().size());
        assertTrue(response.hasNext());
        assertEquals(2L, response.nextCursor());   // 20번째(마지막) 알림의 id
    }

    @Test
    void 마지막_페이지면_hasNext가_false이고_커서가_없다() {
        when(notificationRepository.findByUserIdOrderByIdDesc(eq(USER_ID), any(Pageable.class)))
                .thenReturn(List.of(notification(2L, USER_ID), notification(1L, USER_ID)));

        NotificationPageResponse response = notificationService.getAll(USER_ID, null, 20);

        assertEquals(2, response.notifications().size());
        assertFalse(response.hasNext());
        assertNull(response.nextCursor());
    }

    @Test
    void 커서를_주면_그보다_이전_알림을_조회한다() {
        when(notificationRepository.findByUserIdAndIdLessThanOrderByIdDesc(eq(USER_ID), eq(10L), any(Pageable.class)))
                .thenReturn(List.of(notification(9L, USER_ID)));

        NotificationPageResponse response = notificationService.getAll(USER_ID, 10L, 20);

        assertEquals(1, response.notifications().size());
        verify(notificationRepository, never()).findByUserIdOrderByIdDesc(any(), any());
    }

    // ── 읽음 처리 ────────────────────────────────────────────

    @Test
    void 알림을_읽으면_읽음_시각이_기록된다() {
        Notification n = notification(5L, USER_ID);
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(n));

        notificationService.markRead(USER_ID, 5L);

        assertTrue(n.isRead());
        assertNotNull(n.getReadAt());
    }

    // 남의 알림을 읽음 처리하지 못해야 한다. 존재 여부를 흘리지 않도록 404로 통일.
    @Test
    void 남의_알림은_읽음_처리할_수_없다() {
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(notification(5L, 999L)));

        BusinessException e = assertThrows(BusinessException.class,
                () -> notificationService.markRead(USER_ID, 5L));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 없는_알림을_읽으면_NOT_FOUND다() {
        when(notificationRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> notificationService.markRead(USER_ID, 99L));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    // 이미 읽은 알림을 다시 눌러도 최초 읽은 시각이 유지돼야 한다
    @Test
    void 이미_읽은_알림을_다시_읽어도_최초_시각이_유지된다() {
        Notification n = notification(5L, USER_ID);
        n.markRead();
        var firstReadAt = n.getReadAt();
        when(notificationRepository.findById(5L)).thenReturn(Optional.of(n));

        notificationService.markRead(USER_ID, 5L);

        assertEquals(firstReadAt, n.getReadAt());
    }

    @Test
    void 모두_읽음은_한_번의_갱신으로_처리한다() {
        notificationService.markAllRead(USER_ID);

        verify(notificationRepository).markAllRead(eq(USER_ID), any());
    }

    // ── 생성 ─────────────────────────────────────────────────

    @Test
    void 가입_알림은_본인에게만_생성된다() {
        notificationService.notifySignup(USER_ID, "포포러너");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        assertEquals(USER_ID, captor.getValue().getUserId());
        assertEquals(NotificationType.SIGNUP, captor.getValue().getType());
        assertNull(captor.getValue().getTargetId());
    }

    @Test
    void 공지_게시_알림은_전_회원에게_생성되고_noticeId를_담는다() {
        when(userRepository.findAll()).thenReturn(List.of(user(1L), user(2L), user(3L)));

        notificationService.notifyNoticePublished(7L, NotificationType.NOTICE, "9월 이벤트 안내");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        List<Notification> saved = captor.getValue();
        assertEquals(3, saved.size());
        assertEquals(7L, saved.get(0).getTargetId());
        assertEquals("새 공지가 등록되었습니다", saved.get(0).getTitle());
        assertEquals("9월 이벤트 안내", saved.get(0).getBody());
    }

    @Test
    void 이벤트_게시_알림은_제목이_이벤트로_나간다() {
        when(userRepository.findAll()).thenReturn(List.of(user(1L)));

        notificationService.notifyNoticePublished(7L, NotificationType.EVENT, "가을 러닝 챌린지");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Notification>> captor = ArgumentCaptor.forClass(List.class);
        verify(notificationRepository).saveAll(captor.capture());
        assertEquals("새 이벤트가 등록되었습니다", captor.getValue().get(0).getTitle());
    }

    @Test
    void 이벤트_게시는_푸시도_내보낸다() {
        when(userRepository.findAll()).thenReturn(List.of(user(1L)));

        notificationService.notifyNoticePublished(7L, NotificationType.EVENT, "가을 러닝 챌린지");

        verify(pushSender).sendEvent(7L, "가을 러닝 챌린지");
    }

    @Test
    void 공지_게시는_푸시를_내보내지_않는다() {
        when(userRepository.findAll()).thenReturn(List.of(user(1L)));

        notificationService.notifyNoticePublished(7L, NotificationType.NOTICE, "9월 점검 안내");

        verify(pushSender, never()).sendEvent(any(), any());
    }

    // 회원이 없을 때 빈 saveAll을 날리지 않는다
    @Test
    void 회원이_없으면_알림을_만들지_않는다() {
        when(userRepository.findAll()).thenReturn(List.of());

        notificationService.notifyNoticePublished(7L, NotificationType.NOTICE, "공지");

        verify(notificationRepository, never()).saveAll(any());
    }
}
