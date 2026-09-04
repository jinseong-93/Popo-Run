package com.poporun.popo_run.notification.push;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 카카오 푸시 {@code return_url} 웹훅 수신부. 카카오가 발송 실패 시
 * {@code application/x-www-form-urlencoded}로 POST한다. (우리 API가 아니라 카카오가 호출하는 콜백이므로
 * {@code ApiResponse} 래핑 없이 200 빈 응답만 준다.)
 */
@Tag(name = "푸시 피드백(내부)", description = "카카오 푸시 발송 실패 콜백 수신")
@Slf4j
@RestController
@RequiredArgsConstructor
public class PushFeedbackController {

    private final PushFeedbackService pushFeedbackService;

    @Operation(summary = "카카오 푸시 실패 콜백",
            description = "카카오가 발송 실패(무효 토큰 등) 시 호출합니다. 앱/프론트가 부르는 API가 아닙니다.")
    @PostMapping("/push/kakao/feedback")
    public void feedback(@RequestParam Long userId,
                         @RequestParam String pushToken,
                         @RequestParam(required = false) String newPushToken,
                         @RequestParam(required = false) Long date) {
        log.warn("카카오 푸시 실패 콜백 수신. userId={}, date={}, newPushToken={}",
                userId, date, newPushToken != null ? "있음" : "없음");
        pushFeedbackService.handleFailure(userId, pushToken, newPushToken);
    }
}
