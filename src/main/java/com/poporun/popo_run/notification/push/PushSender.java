package com.poporun.popo_run.notification.push;

import com.poporun.popo_run.notification.entity.NotificationType;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.repository.DeviceRepository;
import com.poporun.popo_run.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 인앱 알림(Notification)이 만들어질 때 그중 일부를 폰 푸시로도 내보낸다.
 *
 * <p>대상은 <b>푸시 수신 동의({@code pushAgreedAt}) + 기기 토큰({@code devices})이 모두 있는 회원</b>이다.
 * 요청 스레드와 분리해({@code @Async}) 발송하고, 개별 실패는 삼켜 로그만 남긴다 —
 * 카카오/FCM 장애가 원래 동작(이벤트 게시 등)을 막으면 안 되기 때문.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PushSender {

    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final KakaoPushClient kakaoPushClient;

    /**
     * 이벤트 게시 시 전 회원(동의자) 대상 푸시 fan-out.
     *
     * <p>회원 수가 커지면 카카오 {@code uuids} 배치(≤100)로 묶는 최적화가 필요하지만,
     * 지금 규모에선 회원별 1건 발송으로 충분하다.
     */
    @Async
    @Transactional(readOnly = true)
    public void sendEvent(Long noticeId, String eventTitle) {
        Map<Long, Device> deviceByUserId = deviceRepository.findAll().stream()
                .collect(Collectors.toMap(d -> d.getUser().getId(), Function.identity(), (a, b) -> b));

        PushContent content = new PushContent(
                "새 이벤트가 등록되었습니다", eventTitle, NotificationType.EVENT, noticeId);

        List<User> targets = userRepository.findAll().stream()
                .filter(u -> u.getPushAgreedAt() != null)
                .filter(u -> deviceByUserId.containsKey(u.getId()))
                .toList();

        int sent = 0;
        for (User user : targets) {
            Device device = deviceByUserId.get(user.getId());
            try {
                kakaoPushClient.send(user.getId(), device.getToken(), device.getOs(), content);
                sent++;
            } catch (Exception e) {
                log.warn("푸시 발송 실패 (건너뜀). userId={}, noticeId={}", user.getId(), noticeId, e);
            }
        }
        log.info("이벤트 푸시 발송: 대상 {}명 중 {}건 성공 (noticeId={})", targets.size(), sent, noticeId);
    }
}
