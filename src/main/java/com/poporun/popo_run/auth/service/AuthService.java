package com.poporun.popo_run.auth.service;

import com.poporun.popo_run.auth.dto.KakaoCheckResponse;
import com.poporun.popo_run.auth.dto.KakaoLoginPurpose;
import com.poporun.popo_run.auth.dto.KakaoLoginRequest;
import com.poporun.popo_run.auth.dto.KakaoUserResponse;
import com.poporun.popo_run.auth.dto.LoginResponse;
import com.poporun.popo_run.auth.jwt.JwtProvider;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.notification.service.NotificationService;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.DeviceOs;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.repository.DeviceRepository;
import com.poporun.popo_run.user.repository.UserRepository;
import com.poporun.popo_run.user.repository.WithdrawnUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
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
    private final WithdrawnUserRepository withdrawnUserRepository;
    private final NotificationService notificationService;
    private final JwtProvider jwtProvider;

    @Transactional
    public LoginResponse kakaoLogin(KakaoLoginRequest request) {
        KakaoUserResponse kakaoUser = kakaoApiClient.getUserInfo(request.accessToken());

        boolean isNewUser = userRepository.findByKakaoId(kakaoUser.id()).isEmpty();
        User user;
        if (isNewUser) {
            // 탈퇴 후 쿨다운 중이면 가입시키지 않는다. 약관 동의 검사보다 먼저 — 동의를 받아놓고
            // 거부하면 사용자가 헛수고를 한 셈이 된다.
            requireRejoinable(kakaoUser.id());
            // 필수 약관 동의 없이는 가입 불가 — 프론트는 이 에러를 받으면 동의 화면을 띄우고 재요청
            if (request.consents() == null) {
                throw new BusinessException(ErrorCode.CONSENT_REQUIRED);
            }
            user = User.builder()
                    .kakaoId(kakaoUser.id())
                    .nickname(availableNickname(kakaoUser.nickname()))
                    .email(kakaoUser.email())
                    .profileImage(kakaoUser.profileImageUrl())
                    .build();
            user.agreeConsents(request.consents().marketing(), request.consents().push());
            user = userRepository.save(user);
            notificationService.notifySignup(user.getId(), user.getNickname());
        } else {
            user = userRepository.findByKakaoId(kakaoUser.id()).get();
            user.updateLastLogin();
        }

        // 디바이스 토큰을 함께 보냈으면 등록/갱신 (PUT /users/me/device와 같은 upsert)
        if (request.deviceToken() != null && request.deviceOs() != null) {
            upsertDevice(user, request.deviceToken(), request.deviceOs());
        }

        String jwt = jwtProvider.createToken(user.getId(), user.getRole());
        return new LoginResponse(jwt, user.getId(), user.getNickname(), isNewUser);
    }

    // 웹 로그인(백오피스·탈퇴 페이지) — 인가 코드를 토큰으로 교환한 뒤 로그인.
    // 앱 로그인과 달리 **가입은 시키지 않는다**: 백오피스는 가입 창구가 아니고,
    // 탈퇴 페이지는 미가입자면 지울 계정 자체가 없으므로 양쪽 다 NOT_A_MEMBER가 맞는 응답이다.
    @Transactional
    public LoginResponse kakaoWebLogin(String code, KakaoLoginPurpose purpose) {
        KakaoUserResponse kakaoUser = kakaoApiClient.getUserInfo(kakaoOAuthClient.getAccessToken(code, purpose));

        User user = userRepository.findByKakaoId(kakaoUser.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_A_MEMBER));
        user.updateLastLogin();

        String jwt = jwtProvider.createToken(user.getId(), user.getRole());
        return new LoginResponse(jwt, user.getId(), user.getNickname(), false);
    }

    public String kakaoAuthorizeUrl(KakaoLoginPurpose purpose) {
        return kakaoOAuthClient.buildAuthorizeUrl(purpose);
    }

    // 가입 여부만 확인한다 — 가입도 로그인도 하지 않고, lastLoginAt도 건드리지 않는다.
    // 앱이 약관 동의 화면을 띄울지, 바로 로그인할지, 재가입 제한 안내를 띄울지 미리 판단하는 용도.
    @Transactional(readOnly = true)
    public KakaoCheckResponse checkRegistered(String kakaoAccessToken) {
        KakaoUserResponse kakaoUser = kakaoApiClient.getUserInfo(kakaoAccessToken);
        if (userRepository.findByKakaoId(kakaoUser.id()).isPresent()) {
            return KakaoCheckResponse.member();
        }
        // 미가입이어도 탈퇴 쿨다운 중일 수 있다 — 이걸 알려주지 않으면 앱이 약관 화면을 띄운 뒤
        // 가입 호출에서야 거부당한다.
        return withdrawnUserRepository.findById(kakaoUser.id())
                .filter(w -> w.isBlockedAt(LocalDateTime.now()))
                .map(w -> KakaoCheckResponse.blockedUntil(w.rejoinableAt()))
                .orElseGet(KakaoCheckResponse::nonMember);
    }

    // 탈퇴 후 쿨다운이 지나지 않았으면 가입을 막는다. 쿨다운이 끝난 이력은 남아 있어도 통과시킨다
    // (일일 배치가 지우지만, 배치 전이라도 기간만 지났으면 가입할 수 있어야 한다).
    private void requireRejoinable(Long kakaoId) {
        withdrawnUserRepository.findById(kakaoId)
                .filter(w -> w.isBlockedAt(LocalDateTime.now()))
                .ifPresent(w -> {
                    throw new BusinessException(ErrorCode.REJOIN_BLOCKED);
                });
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

    /**
     * 가입에 쓸 닉네임을 정한다. 카카오 닉네임을 그대로 쓰되, <b>이미 쓰는 사람이 있으면 숫자를 붙여 비켜간다.</b>
     *
     * <p>닉네임이 유니크해진 뒤로는 흔한 이름(예: 홍길동)으로 두 번째 가입자가 막힐 수 있는데,
     * 가입을 실패시킬 일은 아니다. 보정된 닉네임은 온보딩에서 사용자가 바꾸면 된다.
     */
    private String availableNickname(String kakaoNickname) {
        String base = (kakaoNickname == null || kakaoNickname.isBlank())
                ? DEFAULT_NICKNAME_PREFIX
                : kakaoNickname.trim();
        if (!DEFAULT_NICKNAME_PREFIX.equals(base) && !userRepository.existsByNickname(base)) {
            return base;
        }
        // 난수가 겹칠 수 있어 몇 번 다시 뽑는다. 그래도 못 구하면 회원번호로 확실히 유일하게 만든다.
        for (int i = 0; i < 10; i++) {
            String candidate = base + ThreadLocalRandom.current().nextInt(1000, 10000);
            if (!userRepository.existsByNickname(candidate)) {
                return candidate;
            }
        }
        return base + System.nanoTime();
    }

    // 없으면 insert, 있으면 update (회원당 1행). PUT /users/me/device와 동일.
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
