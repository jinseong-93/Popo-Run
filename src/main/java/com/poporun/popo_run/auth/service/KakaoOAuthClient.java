package com.poporun.popo_run.auth.service;

import com.poporun.popo_run.auth.dto.KakaoTokenResponse;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.Duration;

/**
 * 카카오 OAuth 인가 코드 방식 클라이언트 (백오피스 웹 · 앱 공용).
 *
 * <p>클라이언트는 인가 코드만 받아오므로 서버가 REST API 키로 액세스 토큰을 교환해야 한다.
 * (카카오 JavaScript SDK v2는 팝업 로그인을 지원하지 않고 인가 코드 리다이렉트만 제공한다.)
 *
 * <p>redirect_uri는 백오피스용과 앱용이 다르다. 카카오는 <b>토큰 교환 시 redirect_uri가 인가 요청
 * 때와 정확히 일치</b>해야 하므로, 인가 URL 생성과 토큰 교환이 같은 값을 쓰도록 용도별로 메서드를 나눈다.
 */
@Slf4j
@Component
public class KakaoOAuthClient {

    private static final String AUTHORIZE_URL = "https://kauth.kakao.com/oauth/authorize";

    private final RestClient restClient;
    private final String restApiKey;
    private final String redirectUri;
    private final String appRedirectUri;
    private final String clientSecret;

    public KakaoOAuthClient(RestClient.Builder builder,
                            @Value("${kakao.rest-api-key:}") String restApiKey,
                            @Value("${kakao.redirect-uri:}") String redirectUri,
                            @Value("${kakao.app-redirect-uri:}") String appRedirectUri,
                            @Value("${kakao.client-secret:}") String clientSecret) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = builder
                .baseUrl("https://kauth.kakao.com")
                .requestFactory(factory)
                .build();
        this.restApiKey = restApiKey;
        this.redirectUri = redirectUri;
        this.appRedirectUri = appRedirectUri;
        this.clientSecret = clientSecret;
    }

    // ── 백오피스 웹 ──────────────────────────────────────────────

    // 브라우저를 보낼 카카오 로그인 페이지 주소. REST API 키가 프론트에 노출되지 않도록 서버가 만든다.
    public String buildAuthorizeUrl() {
        return buildAuthorizeUrl(redirectUri);
    }

    // 인가 코드 → 카카오 액세스 토큰
    public String getAccessToken(String code) {
        return getAccessToken(code, redirectUri);
    }

    // ── 앱 ──────────────────────────────────────────────────────

    public String buildAppAuthorizeUrl() {
        return buildAuthorizeUrl(appRedirectUri);
    }

    public String getAppAccessToken(String code) {
        return getAccessToken(code, appRedirectUri);
    }

    // ── 공통 ────────────────────────────────────────────────────

    // 설정이 비어 있어도 앱은 뜨고, 로그인을 실제로 시도할 때만 실패시킨다
    private void requireConfig(String uri) {
        if (restApiKey.isBlank() || uri.isBlank()) {
            throw new BusinessException(ErrorCode.KAKAO_WEB_LOGIN_NOT_CONFIGURED);
        }
    }

    private String buildAuthorizeUrl(String uri) {
        requireConfig(uri);
        return UriComponentsBuilder.fromUriString(AUTHORIZE_URL)
                .queryParam("client_id", restApiKey)
                .queryParam("redirect_uri", uri)
                .queryParam("response_type", "code")
                .build()
                .toUriString();
    }

    private String getAccessToken(String code, String uri) {
        requireConfig(uri);
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "authorization_code");
        form.add("client_id", restApiKey);
        form.add("redirect_uri", uri);
        form.add("code", code);
        // 카카오 콘솔에서 Client Secret을 '사용함'으로 켰다면 필수 — 빠지면 KOE010(Bad client credentials)
        if (!clientSecret.isBlank()) {
            form.add("client_secret", clientSecret);
        }

        try {
            KakaoTokenResponse response = restClient.post()
                    .uri("/oauth/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(KakaoTokenResponse.class);
            if (response == null || response.accessToken() == null) {
                throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
            }
            return response.accessToken();
        } catch (RestClientResponseException e) {
            // 만료·재사용된 인가 코드, redirect_uri 불일치, Client Secret 누락 등.
            // 사용자에게는 일반 메시지만 주고, 원인 구분에 필요한 카카오 응답은 서버 로그로 남긴다.
            log.error("카카오 토큰 교환 실패: {}", e.getResponseBodyAsString());
            throw new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN);
        } catch (RestClientException e) {
            throw new BusinessException(ErrorCode.EXTERNAL_API_ERROR);
        }
    }
}
