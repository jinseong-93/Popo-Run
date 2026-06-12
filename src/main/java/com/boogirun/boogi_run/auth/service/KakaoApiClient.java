package com.boogirun.boogi_run.auth.service;

import com.boogirun.boogi_run.auth.dto.KakaoUserResponse;
import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class KakaoApiClient {

    private final RestClient restClient;

    public KakaoApiClient(RestClient.Builder builder) {
        this.restClient = builder.baseUrl("https://kapi.kakao.com").build();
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
        }
    }
}
