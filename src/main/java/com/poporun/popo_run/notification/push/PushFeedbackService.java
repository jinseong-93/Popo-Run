package com.poporun.popo_run.notification.push;

import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.repository.DeviceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 카카오 푸시 발송 실패 피드백({@code return_url} 웹훅) 처리.
 *
 * <p>카카오는 발송 성공 시 200 빈 응답만 주고, 무효 토큰({@code BadDeviceToken}·{@code Unregistered} 등)은
 * 비동기로 {@code return_url}에 POST해 알려준다. 사유 문자열은 주지 않고 {@code userId}·{@code pushToken}
 * (FCM bypass면 {@code newPushToken})만 온다.
 *
 * <p>온 토큰이 지금 우리 {@code devices}에 있는 그 토큰이면: FCM 대체 토큰이 왔으면 갱신, 아니면 삭제.
 * 그 사이 앱이 새 토큰으로 재등록했으면(토큰 불일치) 건드리지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PushFeedbackService {

    private final DeviceRepository deviceRepository;

    @Transactional
    public void handleFailure(Long userId, String failedToken, String newPushToken) {
        Device device = deviceRepository.findByUserId(userId).orElse(null);
        if (device == null || !device.getToken().equals(failedToken)) {
            log.info("푸시 실패 피드백 무시 (해당 토큰 없음/이미 교체됨). userId={}", userId);
            return;
        }
        if (newPushToken != null && !newPushToken.isBlank()) {
            device.updateToken(newPushToken, device.getOs());
            log.warn("푸시 실패 피드백 → FCM 토큰 갱신. userId={}", userId);
        } else {
            deviceRepository.delete(device);
            log.warn("푸시 실패 피드백 → 죽은 토큰 삭제. userId={}", userId);
        }
    }
}
