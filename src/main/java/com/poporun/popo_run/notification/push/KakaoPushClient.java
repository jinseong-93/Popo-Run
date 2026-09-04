package com.poporun.popo_run.notification.push;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.user.entity.DeviceOs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * 카카오 푸시(<a href="https://developers.kakao.com/docs/ko/push">Kakao Push</a>) 발송 클라이언트.
 *
 * <p><b>bypass 모드</b>로 호출한다 — 토큰은 우리 {@code devices} 테이블이 소스이므로 카카오에
 * 미리 등록({@code /v2/push/register})하지 않고, 발송 시 {@code push_token}을 {@code push_message}
 * 안에 그대로 실어 보낸다. 카카오는 이를 APNs/FCM으로 중계만 한다. 인증은 어드민 키.
 *
 * <p>요청은 <b>{@code application/x-www-form-urlencoded}</b>다 — {@code /v2/push/send}는 JSON 본문을
 * 받지 않는다({@code application/json}이면 {@code code:-2}). {@code uuids}와 {@code push_message}는
 * 각각 JSON 문자열을 폼 필드 값으로 넣는다.
 *
 * <p>발송은 best-effort다. 카카오 장애로 원래 동작(이벤트 게시 등)이 막히면 안 되므로,
 * 오류는 {@link ErrorCode#EXTERNAL_API_ERROR}로 던지고 호출부({@code PushSender})가 삼킨다.
 */
@Slf4j
@Component
public class KakaoPushClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String adminKey;
    // 발송 실패 시 카카오가 POST할 콜백 URL. 비어 있으면(로컬 등) 넣지 않는다.
    private final String returnUrl;
    // APNs 서버 환경. 개발 빌드 토큰은 sandbox, 릴리스(TestFlight/App Store) 빌드 토큰은 production.
    // 카카오 기본값은 production이라, 개발 빌드로 테스트하는 동안은 sandbox로 설정해야 전달된다.
    private final String apnsEnv;

    // baseUrl은 테스트에서 로컬 HTTP 서버로 돌리기 위해 설정값으로 뺐다 (운영은 기본값).
    public KakaoPushClient(RestClient.Builder builder,
                           ObjectMapper objectMapper,
                           @Value("${kakao.push-base-url:https://kapi.kakao.com}") String baseUrl,
                           @Value("${kakao.admin-key:}") String adminKey,
                           @Value("${kakao.push-return-url:}") String returnUrl,
                           @Value("${kakao.push-apns-env:production}") String apnsEnv) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
        this.objectMapper = objectMapper;
        this.adminKey = adminKey;
        this.returnUrl = returnUrl;
        this.apnsEnv = apnsEnv;
    }

    /**
     * 한 기기로 푸시 1건을 보낸다. {@code os}에 따라 {@code for_apns} 또는 {@code for_fcm} 한쪽만 채운다.
     *
     * @param userId 카카오 푸시 uuid로 사용 (실패 콜백에서 사용자 식별용)
     */
    public void send(Long userId, String pushToken, DeviceOs os, PushContent content) {
        if (adminKey.isBlank()) {
            log.warn("카카오 어드민 키가 없어 푸시 발송을 건너뜁니다. userId={}", userId);
            return;
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("bypass", "true");
        form.add("uuids", "[\"" + userId + "\"]");
        form.add("push_message", pushMessageJson(pushToken, os, content));

        try {
            restClient.post()
                    .uri("/v2/push/send")
                    .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + adminKey)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            // 카카오가 4xx/5xx로 거부(요청 자체가 잘못). 무효 토큰은 여기가 아니라
            // return_url 콜백(PushFeedbackController)으로 비동기 통보된다.
            log.warn("카카오 푸시 거부. userId={}, status={}, body={}",
                    userId, e.getStatusCode(), e.getResponseBodyAsString());
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        } catch (RestClientException e) {
            // 타임아웃·연결 실패 등 응답 없는 오류
            log.warn("카카오 푸시 호출 실패. userId={}", userId, e);
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }

    // push_message 폼 필드에 넣을 JSON 문자열. for_apns.message는 문자열, for_fcm.notification은 {title,body}.
    private String pushMessageJson(String pushToken, DeviceOs os, PushContent content) {
        Map<String, Object> customField = new HashMap<>();
        customField.put("type", content.type().name());
        if (content.targetId() != null) {
            customField.put("target_id", String.valueOf(content.targetId()));
        }

        Map<String, Object> platform = new HashMap<>();
        platform.put("push_token", pushToken);
        platform.put("custom_field", customField);
        if (!returnUrl.isBlank()) {
            platform.put("return_url", returnUrl);
        }
        if (os == DeviceOs.IOS) {
            platform.put("apns_env", apnsEnv);
            platform.put("sound", "default");
            platform.put("message", content.title() + ": " + content.body());
        } else {
            platform.put("priority", "high");
            platform.put("notification", Map.of("title", content.title(), "body", content.body()));
        }

        Map<String, Object> pushMessage = Map.of(os == DeviceOs.IOS ? "for_apns" : "for_fcm", platform);
        try {
            return objectMapper.writeValueAsString(pushMessage);
        } catch (JsonProcessingException e) {
            // 단순 Map이라 사실상 발생하지 않는다
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }
}
