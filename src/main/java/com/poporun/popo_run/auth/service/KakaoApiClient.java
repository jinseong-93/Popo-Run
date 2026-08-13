package com.poporun.popo_run.auth.service;

import com.poporun.popo_run.auth.dto.KakaoUserResponse;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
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

@Slf4j
@Component
public class KakaoApiClient {

    private final RestClient restClient;
    private final String adminKey;

    public KakaoApiClient(RestClient.Builder builder,
                          @Value("${kakao.admin-key:}") String adminKey) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder
                .baseUrl("https://kapi.kakao.com")
                .requestFactory(factory)
                .build();
        this.adminKey = adminKey;
    }

    // 카카오 액세스 토큰으로 유저 정보 조회. 토큰이 유효하지 않으면 INVALID_KAKAO_TOKEN
    public KakaoUserResponse getUserInfo(String accessToken) {
        try {
            return restClient.get()
                    .uri("/v2/user/me")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .retrieve()
                    .body(KakaoUserResponse.class);
        } catch (RestClientResponseException e) {
            throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
        } catch (RestClientException e) {
            // 타임아웃·연결 실패 등 카카오 응답 자체가 없는 네트워크 장애
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }

    // 회원 탈퇴 시 카카오 연결 끊기. 탈퇴 시점에는 사용자의 카카오 토큰이 없으므로
    // 어드민 키로 회원번호(kakaoId)를 지정해 호출한다.
    // 실패해도 예외를 던지지 않는다 — 카카오 장애로 탈퇴 자체가 막히면 안 되기 때문.
    public void unlink(Long kakaoId) {
        if (adminKey.isBlank()) {
            log.warn("카카오 어드민 키가 설정되지 않아 연결 끊기를 건너뜁니다. kakaoId={}", kakaoId);
            return;
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("target_id_type", "user_id");
        form.add("target_id", String.valueOf(kakaoId));

        try {
            restClient.post()
                    .uri("/v1/user/unlink")
                    .header(HttpHeaders.AUTHORIZATION, "KakaoAK " + adminKey)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            // 이미 연결이 끊긴 회원, 어드민 키 오류, 카카오 장애 등. 탈퇴는 그대로 진행한다.
            log.warn("카카오 연결 끊기 실패 (탈퇴는 계속 진행). kakaoId={}", kakaoId, e);
        }
    }
}
