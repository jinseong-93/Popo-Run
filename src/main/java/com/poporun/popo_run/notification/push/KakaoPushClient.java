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
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 카카오 푸시(<a href="https://developers.kakao.com/docs/ko/push">Kakao Push</a>) 발송 클라이언트.
 *
 * <p><b>bypass 모드</b>로 호출한다 — 토큰은 우리 {@code devices} 테이블이 소스이므로 카카오에
 * 미리 등록하지 않고, 발송 시 {@code push_token}을 그대로 실어 보낸다. 카카오는 이를 APNs/FCM으로
 * 중계만 한다. 인증은 {@code KakaoApiClient.unlink}와 같은 어드민 키.
 *
 * <p>발송은 best-effort다. 카카오 장애로 원래 동작(이벤트 게시 등)이 막히면 안 되므로,
 * 네트워크 오류는 {@link ErrorCode#EXTERNAL_API_ERROR}로 던지고 호출부({@code PushSender})가 삼킨다.
 */
@Slf4j
@Component
public class KakaoPushClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String adminKey;

    public KakaoPushClient(RestClient.Builder builder,
                           ObjectMapper objectMapper,
                           @Value("${kakao.admin-key:}") String adminKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder
                .baseUrl("https://kapi.kakao.com")
                .requestFactory(factory)
                .build();
        this.objectMapper = objectMapper;
        this.adminKey = adminKey;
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
        byte[] payload;
        try {
            // Map을 넘기면 Jackson 컨버터가 Content-Type에 ;charset=UTF-8을 붙여 카카오가 400(-2)으로 거부한다.
            // 미리 바이트로 직렬화해 보내면 Content-Type은 application/json 그대로 나간다.
            payload = objectMapper.writeValueAsBytes(body(userId, pushToken, os, content));
        } catch (JsonProcessingException e) {
            log.warn("카카오 푸시 본문 직렬화 실패. userId={}", userId, e);
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
        try {
            restClient.post()
                    .uri("/v2/push/send")
                    .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + adminKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            // 카카오가 4xx/5xx로 거부. 상태·본문을 남겨야 원인(APNs 환경/번들ID/키/uuid 등)을 알 수 있다.
            // 무효 토큰 통보는 별도 return_url 콜백(미구현)이라 여기선 알 수 없다.
            log.warn("카카오 푸시 거부. userId={}, status={}, body={}",
                    userId, e.getStatusCode(), e.getResponseBodyAsString());
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        } catch (RestClientException e) {
            // 타임아웃·연결 실패 등 응답 없는 오류
            log.warn("카카오 푸시 호출 실패. userId={}", userId, e);
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }

    private Map<String, Object> body(Long userId, String pushToken, DeviceOs os, PushContent content) {
        Map<String, Object> customField = new HashMap<>();
        customField.put("type", content.type().name());
        if (content.targetId() != null) {
            customField.put("target_id", String.valueOf(content.targetId()));
        }

        Map<String, Object> platform = new HashMap<>();
        platform.put("push_token", pushToken);
        platform.put("custom_field", customField);
        if (os == DeviceOs.IOS) {
            platform.put("sound", "default");
            platform.put("message", Map.of("title", content.title(), "body", content.body()));
        } else {
            platform.put("priority", "high");
            platform.put("notification", Map.of("title", content.title(), "body", content.body()));
        }

        Map<String, Object> pushMessage = new HashMap<>();
        pushMessage.put(os == DeviceOs.IOS ? "for_apns" : "for_fcm", platform);

        Map<String, Object> body = new HashMap<>();
        body.put("bypass", true);
        body.put("uuids", List.of(String.valueOf(userId)));
        body.put("push_message", pushMessage);
        return body;
    }
}
