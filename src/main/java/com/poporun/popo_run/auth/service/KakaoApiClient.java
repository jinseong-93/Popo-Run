package com.poporun.popo_run.auth.service;

import com.poporun.popo_run.auth.dto.KakaoUserResponse;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

@Component
public class KakaoApiClient {

    private final RestClient restClient;

    public KakaoApiClient(RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder
                .baseUrl("https://kapi.kakao.com")
                .requestFactory(factory)
                .build();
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
}
