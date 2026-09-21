package com.poporun.popo_run.notification.push;

import com.poporun.popo_run.notification.entity.NotificationType;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 인앱 알림(Notification)이 만들어질 때 그중 일부를 폰 푸시로도 내보낸다.
 *
 * <p>대상은 <b>{@code devices}에 푸시 토큰이 등록된 모든 회원</b>이다. 수신 거부는 기기의 OS 알림
 * 설정에서 처리하므로 서버는 별도 동의 상태를 두지 않는다. 요청 스레드와 분리해({@code @Async})
 * 발송하고, 개별 실패는 삼켜 로그만 남긴다 — 카카오/FCM 장애가 원래 동작(이벤트 게시 등)을
 * 막으면 안 되기 때문.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PushSender {

    private final DeviceRepository deviceRepository;
    private final KakaoPushClient kakaoPushClient;

    /**
     * 이벤트 게시 시 토큰이 등록된 전 기기 대상 푸시 fan-out.
     *
     * <p>회원 수가 커지면 카카오 {@code uuids} 배치(≤100)로 묶는 최적화가 필요하지만,
     * 지금 규모에선 기기별 1건 발송으로 충분하다.
     */
    @Async
    @Transactional(readOnly = true)
    public void sendEvent(Long noticeId, String eventTitle) {
        PushContent content = new PushContent(
                "새 이벤트가 등록되었습니다", eventTitle, NotificationType.EVENT, noticeId);

        List<Device> devices = deviceRepository.findAll();
        int sent = 0;
        for (Device device : devices) {
            Long userId = device.getUser().getId();
            try {
                kakaoPushClient.send(userId, device.getToken(), device.getOs(), content);
                sent++;
            } catch (Exception e) {
                log.warn("푸시 발송 실패 (건너뜀). userId={}, noticeId={}", userId, noticeId, e);
            }
        }
        log.info("이벤트 푸시 발송: 기기 {}대 중 {}건 성공 (noticeId={})", devices.size(), sent, noticeId);
    }
}
