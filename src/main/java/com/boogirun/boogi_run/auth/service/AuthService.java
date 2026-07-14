package com.boogirun.boogi_run.auth.service;

import com.boogirun.boogi_run.auth.dto.KakaoLoginRequest;
import com.boogirun.boogi_run.auth.dto.KakaoUserResponse;
import com.boogirun.boogi_run.auth.dto.LoginResponse;
import com.boogirun.boogi_run.auth.dto.TestLoginRequest;
import com.boogirun.boogi_run.auth.jwt.JwtProvider;
import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.user.entity.Device;
import com.boogirun.boogi_run.user.entity.DeviceOs;
import com.boogirun.boogi_run.user.entity.User;
import com.boogirun.boogi_run.user.repository.DeviceRepository;
import com.boogirun.boogi_run.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class AuthService {

    // 카카오 프로필 동의 항목이 없으면 닉네임이 안 올 수 있음 → "부기러너"+4자리 난수로 구분
    private static final String DEFAULT_NICKNAME_PREFIX = "부기러너";

    // 테스트 계정 전용 kakaoId — 실제 카카오 회원번호는 양수라 충돌 불가
    private static final Long TEST_KAKAO_ID = -1L;
    private static final String TEST_NICKNAME = "테스트러너";

    private final KakaoApiClient kakaoApiClient;
    private final UserRepository userRepository;
    private final DeviceRepository deviceRepository;
    private final JwtProvider jwtProvider;

    // 미설정(빈 값)이면 테스트 로그인 비활성화
    @Value("${test-login.secret:}")
    private String testLoginSecret;

    @Transactional
    public LoginResponse kakaoLogin(KakaoLoginRequest request) {
        KakaoUserResponse kakaoUser = kakaoApiClient.getUserInfo(request.accessToken());

        boolean isNewUser = userRepository.findByKakaoId(kakaoUser.id()).isEmpty();
        User user;
        if (isNewUser) {
            user = userRepository.save(User.builder()
                    .kakaoId(kakaoUser.id())
                    .nickname(kakaoUser.nickname() != null ? kakaoUser.nickname() : generateDefaultNickname())
                    .email(kakaoUser.email())
                    .profileImage(kakaoUser.profileImageUrl())
                    .build());
        } else {
            user = userRepository.findByKakaoId(kakaoUser.id()).get();
            user.updateLastLogin();
        }

        if (request.deviceToken() != null && request.deviceOs() != null) {
            upsertDevice(user, request.deviceToken(), request.deviceOs());
        }

        String jwt = jwtProvider.createToken(user.getId());
        return new LoginResponse(jwt, user.getId(), user.getNickname(), isNewUser);
    }

    // 카카오 없이 로그인하는 프론트 개발용 테스트 계정 — 시크릿 일치 시 고정 테스트 유저로 JWT 발급
    @Transactional
    public LoginResponse testLogin(TestLoginRequest request) {
        if (testLoginSecret.isBlank() || !testLoginSecret.equals(request.secret())) {
            throw new BusinessException(ErrorCode.INVALID_TEST_LOGIN_SECRET);
        }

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

        String jwt = jwtProvider.createToken(user.getId());
        return new LoginResponse(jwt, user.getId(), user.getNickname(), isNewUser);
    }

    // 예: 부기러너3847 (1000~9999)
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
