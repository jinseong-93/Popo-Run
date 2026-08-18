package com.poporun.popo_run.auth.service;

import com.poporun.popo_run.auth.dto.ConsentRequest;
import com.poporun.popo_run.auth.dto.KakaoCodeLoginRequest;
import com.poporun.popo_run.auth.dto.KakaoLoginRequest;
import com.poporun.popo_run.auth.dto.KakaoUserResponse;
import com.poporun.popo_run.auth.dto.LoginResponse;
import com.poporun.popo_run.auth.jwt.JwtProvider;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.DeviceOs;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.repository.DeviceRepository;
import com.poporun.popo_run.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class AuthService {

    // 카카오 프로필 동의 항목이 없으면 닉네임이 안 올 수 있음 → "포포러너"+4자리 난수로 구분
    private static final String DEFAULT_NICKNAME_PREFIX = "포포러너";

    // 테스트 계정 전용 kakaoId — 실제 카카오 회원번호는 양수라 충돌 불가
    private static final Long TEST_KAKAO_ID = -1L;
    private static final String TEST_NICKNAME = "테스트러너";

    private final KakaoApiClient kakaoApiClient;
    private final KakaoOAuthClient kakaoOAuthClient;
    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final JwtProvider jwtProvider;

    // 앱 로그인 (SDK 방식) — 앱이 카카오 SDK로 받은 액세스 토큰을 그대로 보낸다
    @Transactional
    public LoginResponse kakaoLogin(KakaoLoginRequest request) {
        return loginWithKakaoAccessToken(request.accessToken(), request.consents(),
                request.deviceToken(), request.deviceOs());
    }

    // 앱 로그인 (인가 코드 방식) — 앱은 인가 코드만 받아오고, 토큰 교환은 서버가 한다.
    // SDK 방식과 달리 카카오 액세스 토큰이 앱을 거치지 않는다.
    @Transactional
    public LoginResponse kakaoAppCodeLogin(KakaoCodeLoginRequest request) {
        String kakaoAccessToken = kakaoOAuthClient.getAppAccessToken(request.code());
        return loginWithKakaoAccessToken(kakaoAccessToken, request.consents(),
                request.deviceToken(), request.deviceOs());
    }

    // 백오피스 웹 로그인 — 인가 코드를 토큰으로 교환한 뒤 로그인.
    // 앱 로그인과 달리 **가입은 시키지 않는다** (백오피스는 가입 창구가 아님).
    @Transactional
    public LoginResponse kakaoWebLogin(String code) {
        KakaoUserResponse kakaoUser = kakaoApiClient.getUserInfo(kakaoOAuthClient.getAccessToken(code));

        User user = userRepository.findByKakaoId(kakaoUser.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_A_MEMBER));
        user.updateLastLogin();

        String jwt = jwtProvider.createToken(user.getId(), user.getRole());
        return new LoginResponse(jwt, user.getId(), user.getNickname(), false);
    }

    public String kakaoAuthorizeUrl() {
        return kakaoOAuthClient.buildAuthorizeUrl();
    }

    public String kakaoAppAuthorizeUrl() {
        return kakaoOAuthClient.buildAppAuthorizeUrl();
    }

    // 카카오 없이 로그인하는 프론트 개발용 테스트 계정 — 고정 테스트 유저로 JWT 발급
    // ⚠️ 개발 단계 전용: 운영(공모전 제출) 전 제거 (DEV_PLAN Phase 6 체크리스트)
    @Transactional
    public LoginResponse testLogin() {
        boolean isNewUser = userRepository.findByKakaoId(TEST_KAKAO_ID).isEmpty();
        User user;
        if (isNewUser) {
            user = userRepository.save(User.builder()
                    .kakaoId(TEST_KAKAO_ID)
                    .nickname(TEST_NICKNAME)
                    .build());
        } else {
            user = userRepository.findByKakaoId(TEST_KAKAO_ID).get();
            user.updateLastLogin();
        }

        String jwt = jwtProvider.createToken(user.getId(), user.getRole());
        return new LoginResponse(jwt, user.getId(), user.getNickname(), isNewUser);
    }

    // 카카오 액세스 토큰으로 회원 확인/가입 후 우리 JWT를 발급한다.
    // SDK 방식과 인가 코드 방식은 토큰을 얻는 경로만 다르고 이후 처리가 같아 여기로 모은다.
    private LoginResponse loginWithKakaoAccessToken(String kakaoAccessToken, ConsentRequest consents,
                                                    String deviceToken, DeviceOs deviceOs) {
        KakaoUserResponse kakaoUser = kakaoApiClient.getUserInfo(kakaoAccessToken);

        boolean isNewUser = userRepository.findByKakaoId(kakaoUser.id()).isEmpty();
        User user;
        if (isNewUser) {
            // 필수 약관 동의 없이는 가입 불가 — 프론트는 이 에러를 받으면 동의 화면을 띄우고 재요청
            if (consents == null) {
                throw new BusinessException(ErrorCode.CONSENT_REQUIRED);
            }
            user = User.builder()
                    .kakaoId(kakaoUser.id())
                    .nickname(kakaoUser.nickname() != null ? kakaoUser.nickname() : generateDefaultNickname())
                    .email(kakaoUser.email())
                    .profileImage(kakaoUser.profileImageUrl())
                    .build();
            user.agreeConsents(consents.marketing());
            user = userRepository.save(user);
        } else {
            user = userRepository.findByKakaoId(kakaoUser.id()).get();
            user.updateLastLogin();
        }

        if (deviceToken != null && deviceOs != null) {
            upsertDevice(user, deviceToken, deviceOs);
        }

        String jwt = jwtProvider.createToken(user.getId(), user.getRole());
        return new LoginResponse(jwt, user.getId(), user.getNickname(), isNewUser);
    }

    // 예: 포포러너3847 (1000~9999)
    private String generateDefaultNickname() {
        return DEFAULT_NICKNAME_PREFIX + ThreadLocalRandom.current().nextInt(1000, 10000);
    }

    private void upsertDevice(User user, String token, DeviceOs os) {
        deviceRepository.findByUserId(user.getId())
                .ifPresentOrElse(
                        device -> device.updateToken(token, os),
                        () -> deviceRepository.save(Device.builder()
                                .user(user)
                                .token(token)
                                .os(os)
                                .build()));
    }
}
