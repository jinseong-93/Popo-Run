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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final PushSender pushSender;

    // ── 조회 ─────────────────────────────────────────────────

    // 안 읽은 알림 전체. 홈의 빨간 점은 이 응답이 비었는지로 판단하면 된다.
    @Transactional(readOnly = true)
    public List<NotificationResponse> getUnread(Long userId) {
        return notificationRepository.findByUserIdAndReadAtIsNullOrderByIdDesc(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    // 전체 알림(읽음 포함). cursor가 없으면 첫 페이지.
    // size+1건을 가져와 hasNext를 판단하고, 초과분은 잘라낸다 — 별도 count 쿼리를 피하기 위함.
    @Transactional(readOnly = true)
    public NotificationPageResponse getAll(Long userId, Long cursor, int size) {
        PageRequest limit = PageRequest.of(0, size + 1);
        List<Notification> found = (cursor == null)
                ? notificationRepository.findByUserIdOrderByIdDesc(userId, limit)
                : notificationRepository.findByUserIdAndIdLessThanOrderByIdDesc(userId, cursor, limit);

        boolean hasNext = found.size() > size;
        List<NotificationResponse> page = found.stream()
                .limit(size)
                .map(NotificationResponse::from)
                .toList();
        return NotificationPageResponse.of(page, hasNext);
    }

    // ── 읽음 처리 ────────────────────────────────────────────

    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        // 남의 알림을 읽음 처리하지 못하게 막는다. 존재 여부를 흘리지 않도록 404로 통일.
        if (!notification.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }
        notification.markRead();
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.markAllRead(userId, LocalDateTime.now());
    }

    // ── 생성 ─────────────────────────────────────────────────

    // 회원가입 완료 알림 — 가입한 본인에게 1건
    @Transactional
    public void notifySignup(Long userId, String nickname) {
        notificationRepository.save(Notification.builder()
                .userId(userId)
                .type(NotificationType.SIGNUP)
                .title("포포런 가입을 환영합니다")
                .body(nickname + "님, 부산 갈맷길을 함께 달려요!")
                .build());
    }

    // 스탬프 획득 알림 — 딴 본인에게 1건. 재획득도 알리므로 몇 회째인지 함께 보여준다
    @Transactional
    public void notifyStamp(Long userId, String stampName, int count) {
        notificationRepository.save(Notification.builder()
                .userId(userId)
                .type(NotificationType.STAMP)
                .title(count == 1 ? "새 스탬프를 획득했습니다" : "스탬프를 다시 획득했습니다")
                .body(stampName + " · " + count + "회")
                .build());
    }

    /**
     * 공지·이벤트가 게시될 때 전 회원에게 알림을 만든다.
     *
     * <p>가입 시점과 무관하게 <b>지금 있는 회원 전체</b>가 대상이다. 이후 가입자는 이 공지의 알림을
     * 받지 않는다 — 가입하자마자 과거 공지 수십 건이 안 읽음으로 쌓이는 것을 막기 위함이다.
     *
     * <p>알림 생성이 실패해도 공지 게시 자체는 성공시켜야 하므로 호출부에서 예외를 삼킨다.
     */
    @Transactional
    public void notifyNoticePublished(Long noticeId, NotificationType type, String title) {
        List<Long> userIds = userRepository.findAll().stream().map(User::getId).toList();
        if (userIds.isEmpty()) {
            return;
        }
        List<Notification> notifications = userIds.stream()
                .map(userId -> Notification.builder()
                        .userId(userId)
                        .type(type)
                        .title(type == NotificationType.EVENT
                                ? "새 이벤트가 등록되었습니다"
                                : "새 공지가 등록되었습니다")
                        .body(title)
                        .targetId(noticeId)
                        .build())
                .toList();
        notificationRepository.saveAll(notifications);
        log.info("{} 알림 {}건 생성 (noticeId={})", type, notifications.size(), noticeId);

        // 이벤트만 폰 푸시로도 내보낸다 (공지는 인앱 알림함으로만). 발송은 비동기 best-effort.
        if (type == NotificationType.EVENT) {
            pushSender.sendEvent(noticeId, title);
        }
    }
}
