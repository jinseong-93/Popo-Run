package com.poporun.popo_run.auth.service;

import com.poporun.popo_run.auth.dto.ConsentRequest;
import com.poporun.popo_run.auth.dto.KakaoCheckResponse;
import com.poporun.popo_run.auth.dto.KakaoLoginPurpose;
import com.poporun.popo_run.auth.dto.KakaoLoginRequest;
import com.poporun.popo_run.auth.dto.KakaoWebLoginRequest;
import com.poporun.popo_run.auth.dto.KakaoUserResponse;
import com.poporun.popo_run.auth.dto.LoginResponse;
import com.poporun.popo_run.auth.jwt.JwtProvider;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.DeviceOs;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.entity.UserRole;
import com.poporun.popo_run.user.entity.WithdrawnUser;
import com.poporun.popo_run.user.repository.DeviceRepository;
import com.poporun.popo_run.user.repository.UserRepository;
import com.poporun.popo_run.notification.service.NotificationService;
import com.poporun.popo_run.user.repository.WithdrawnUserRepository;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private KakaoApiClient kakaoApiClient;
    @Mock
    private KakaoOAuthClient kakaoOAuthClient;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DeviceRepository deviceRepository;
    @Mock
    private WithdrawnUserRepository withdrawnUserRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private JwtProvider jwtProvider;

    @InjectMocks
    private AuthService authService;

    private static final Long KAKAO_ID = 123456789L;

    private KakaoUserResponse kakaoUser() {
        return new KakaoUserResponse(KAKAO_ID,
                new KakaoUserResponse.KakaoAccount(
                        new KakaoUserResponse.Profile("홍길동", "https://img.example.com/p.jpg"),
                        "runner@example.com"));
    }

    private ConsentRequest consents(boolean marketing) {
        return consents(marketing, false);
    }

    private ConsentRequest consents(boolean marketing, boolean push) {
        return new ConsentRequest(true, true, true, marketing, push);
    }

    private User existingUser() {
        User user = User.builder()
                .kakaoId(KAKAO_ID)
                .nickname("홍길동")
                .profileImage("https://img.example.com/p.jpg")
                .build();
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    @Test
    void 신규_유저는_가입_처리되고_isNewUser가_true다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", consents(false), null, null));

        assertTrue(response.isNewUser());
        assertEquals(1L, response.userId());
        assertEquals("홍길동", response.nickname());
        assertEquals("our-jwt", response.accessToken());
        verify(userRepository).save(argThat(saved ->
                "runner@example.com".equals(saved.getEmail())));
    }

    @Test
    void 카카오_닉네임이_없으면_포포러너_4자리_난수로_저장된다() {
        KakaoUserResponse noProfile = new KakaoUserResponse(KAKAO_ID,
                new KakaoUserResponse.KakaoAccount(null, null));
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(noProfile);
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", consents(false), null, null));

        assertTrue(response.nickname().matches("포포러너\\d{4}"));
    }

    // 닉네임이 유니크해진 뒤로는 흔한 이름이 겹칠 수 있는데, 가입을 막을 일은 아니라 숫자를 붙여 비켜간다
    @Test
    void 카카오_닉네임이_이미_쓰이고_있으면_숫자를_붙여_가입시킨다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.existsByNickname("홍길동")).thenReturn(true);
        when(userRepository.existsByNickname(argThat(n -> n.matches("홍길동\\d{4}")))).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", consents(false), null, null));

        assertTrue(response.isNewUser());
        assertTrue(response.nickname().matches("홍길동\\d{4}"),
                "겹치는 닉네임은 숫자를 붙여 비켜가야 한다: " + response.nickname());
    }

    @Test
    void 카카오_닉네임이_비어있지_않고_안_겹치면_그대로_쓴다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.existsByNickname("홍길동")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", consents(false), null, null));

        assertEquals("홍길동", response.nickname());
    }

    @Test
    void 기존_유저는_재로그인_처리되고_isNewUser가_false다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", consents(false), null, null));

        assertFalse(response.isNewUser());
        assertEquals(1L, response.userId());
        verify(userRepository, never()).save(any(User.class));
    }

    // 디바이스 토큰은 재발급마다 PUT /users/me/device로 갱신하는 게 기본이나,
    // 최초 등록 편의를 위해 로그인에도 함께 실어 보낼 수 있다 (upsert).
    @Test
    void 로그인에_디바이스_토큰이_없으면_devices를_건드리지_않는다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(false), null, null));

        verifyNoInteractions(deviceRepository);
    }

    @Test
    void 로그인에_디바이스_토큰을_보내면_기존_행이_없을_때_insert한다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");
        when(deviceRepository.findByUserId(1L)).thenReturn(Optional.empty());

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(false), "fcm-tok", DeviceOs.ANDROID));

        verify(deviceRepository).save(argThat(d ->
                "fcm-tok".equals(d.getToken()) && d.getOs() == DeviceOs.ANDROID));
    }

    @Test
    void 로그인에_디바이스_토큰을_보내면_기존_행이_있을_때_update한다() {
        Device existing = Device.builder().user(existingUser()).token("old").os(DeviceOs.ANDROID).build();
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");
        when(deviceRepository.findByUserId(1L)).thenReturn(Optional.of(existing));

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(false), "new-tok", DeviceOs.IOS));

        verify(deviceRepository, never()).save(any());
        org.junit.jupiter.api.Assertions.assertEquals("new-tok", existing.getToken());
        org.junit.jupiter.api.Assertions.assertEquals(DeviceOs.IOS, existing.getOs());
    }

    @Test
    void 로그인에_토큰만_있고_OS가_없으면_devices를_건드리지_않는다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(false), "fcm-tok", null));

        verifyNoInteractions(deviceRepository);
    }

    @Test
    void 테스트_로그인은_테스트_계정을_자동_생성하고_JWT를_발급한다() {
        when(userRepository.findByKakaoId(-1L)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 99L);
            return saved;
        });
        when(jwtProvider.createToken(99L, UserRole.USER)).thenReturn("test-jwt");

        LoginResponse response = authService.testLogin();

        assertTrue(response.isNewUser());
        assertEquals(99L, response.userId());
        assertEquals("테스트러너", response.nickname());
        assertEquals("test-jwt", response.accessToken());
        verify(userRepository).save(argThat(saved -> Long.valueOf(-1L).equals(saved.getKakaoId())));
    }

    @Test
    void 테스트_로그인_기존_테스트_계정이_있으면_재사용하고_isNewUser가_false다() {
        User testUser = User.builder().kakaoId(-1L).nickname("테스트러너").build();
        ReflectionTestUtils.setField(testUser, "id", 99L);
        when(userRepository.findByKakaoId(-1L)).thenReturn(Optional.of(testUser));
        when(jwtProvider.createToken(99L, UserRole.USER)).thenReturn("test-jwt");

        LoginResponse response = authService.testLogin();

        assertFalse(response.isNewUser());
        assertEquals(99L, response.userId());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void 신규_가입시_필수_약관_동의_시각이_기록되고_마케팅_미동의면_null이다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(false), null, null));

        verify(userRepository).save(argThat(saved ->
                saved.getTermsAgreedAt() != null
                        && saved.getPrivacyAgreedAt() != null
                        && saved.getLocationAgreedAt() != null
                        && saved.getMarketingAgreedAt() == null));
    }

    @Test
    void 신규_가입시_마케팅에_동의하면_동의_시각이_기록된다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(true), null, null));

        verify(userRepository).save(argThat(saved -> saved.getMarketingAgreedAt() != null));
    }

    @Test
    void 신규_가입시_푸시에_동의하면_동의_시각이_기록된다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(false, true), null, null));

        verify(userRepository).save(argThat(saved ->
                saved.getPushAgreedAt() != null && saved.getMarketingAgreedAt() == null));
    }

    @Test
    void 신규_가입인데_동의_정보가_없으면_가입되지_않고_400이다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.kakaoLogin(new KakaoLoginRequest("kakao-token", null, null, null)));

        assertEquals(ErrorCode.CONSENT_REQUIRED, e.getErrorCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void 기존_회원은_동의_정보가_없어도_로그인된다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", null, null, null));

        assertEquals("our-jwt", response.accessToken());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void 웹_로그인은_인가_코드를_교환해_가입된_회원에게_JWT를_발급한다() {
        when(kakaoOAuthClient.getAccessToken("auth-code", KakaoLoginPurpose.BACKOFFICE)).thenReturn("kakao-token");
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoWebLogin("auth-code", KakaoLoginPurpose.BACKOFFICE);

        assertEquals("our-jwt", response.accessToken());
        assertEquals(1L, response.userId());
        assertFalse(response.isNewUser());
    }

    @Test
    void 웹_로그인은_가입되지_않은_계정이면_가입시키지_않고_거부한다() {
        when(kakaoOAuthClient.getAccessToken("auth-code", KakaoLoginPurpose.BACKOFFICE)).thenReturn("kakao-token");
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.kakaoWebLogin("auth-code", KakaoLoginPurpose.BACKOFFICE));

        assertEquals(ErrorCode.NOT_A_MEMBER, e.getErrorCode());
        verify(userRepository, never()).save(any(User.class));
    }

    // 카카오는 토큰 교환 시 redirect_uri가 인가 요청 때와 정확히 일치해야 하므로,
    // 탈퇴 페이지에서 온 요청이 백오피스용 redirect_uri로 교환되면 안 된다.
    @Test
    void 탈퇴_페이지_로그인은_탈퇴용_redirect_uri로_코드를_교환한다() {
        when(kakaoOAuthClient.getAccessToken("auth-code", KakaoLoginPurpose.WITHDRAW)).thenReturn("kakao-token");
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoWebLogin("auth-code", KakaoLoginPurpose.WITHDRAW);

        assertEquals("our-jwt", response.accessToken());
        verify(kakaoOAuthClient).getAccessToken("auth-code", KakaoLoginPurpose.WITHDRAW);
    }

    @Test
    void 탈퇴_페이지_로그인도_가입되지_않은_계정이면_거부한다() {
        when(kakaoOAuthClient.getAccessToken("auth-code", KakaoLoginPurpose.WITHDRAW)).thenReturn("kakao-token");
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.kakaoWebLogin("auth-code", KakaoLoginPurpose.WITHDRAW));

        assertEquals(ErrorCode.NOT_A_MEMBER, e.getErrorCode());
    }

    @Test
    void 인가_페이지_주소는_요청받은_용도로_생성된다() {
        when(kakaoOAuthClient.buildAuthorizeUrl(KakaoLoginPurpose.WITHDRAW)).thenReturn("https://kauth.kakao.com/withdraw");

        assertEquals("https://kauth.kakao.com/withdraw",
                authService.kakaoAuthorizeUrl(KakaoLoginPurpose.WITHDRAW));
    }

    // 백오피스는 purpose 없이 { code }만 보내던 기존 요청을 그대로 쓴다 — 기본값이 깨지면 백오피스 로그인이 죽는다.
    @Test
    void 웹_로그인_요청에_용도가_없으면_백오피스로_간주한다() {
        assertEquals(KakaoLoginPurpose.BACKOFFICE, new KakaoWebLoginRequest("auth-code", null).purpose());
    }

    @Test
    void 가입_여부_확인은_가입된_회원이면_true를_반환한다() {
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));

        assertTrue(authService.checkRegistered("kakao-token").registered());
    }

    @Test
    void 가입_여부_확인은_미가입이면_false를_반환한다() {
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());

        assertFalse(authService.checkRegistered("kakao-token").registered());
    }

    // 확인만 하는 API라 계정을 만들거나 로그인 상태를 바꿔서는 안 된다.
    @Test
    void 가입_여부_확인은_가입시키지도_로그인시키지도_않는다() {
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());

        authService.checkRegistered("kakao-token");

        verify(userRepository, never()).save(any(User.class));
        verify(jwtProvider, never()).createToken(any(), any());
    }

    // ── 재가입 제한(탈퇴 후 7일) ─────────────────────────────
    // ⚠️ 테스트 배포 기간 동안 쿨다운을 0으로 해제해 둬서 아래 차단 검증 3건은 @Disabled 상태다.

    @Test
    @Disabled("재가입 쿨다운 임시 해제 (2026-08-28) — 운영 배포 전 WithdrawnUser.REJOIN_COOLDOWN 복구와 함께 되살린다")
    void 탈퇴_후_7일이_지나지_않으면_재가입이_거부된다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(withdrawnUserRepository.findById(KAKAO_ID))
                .thenReturn(Optional.of(WithdrawnUser.of(KAKAO_ID, LocalDateTime.now().minusDays(3))));

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.kakaoLogin(new KakaoLoginRequest("kakao-token", consents(false), null, null)));

        assertEquals(ErrorCode.REJOIN_BLOCKED, e.getErrorCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void 탈퇴_후_7일이_지났으면_재가입할_수_있다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(withdrawnUserRepository.findById(KAKAO_ID))
                .thenReturn(Optional.of(WithdrawnUser.of(KAKAO_ID, LocalDateTime.now().minusDays(8))));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtProvider.createToken(any(), any())).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", consents(false), null, null));

        assertTrue(response.isNewUser());
        verify(userRepository).save(any(User.class));
    }

    // 동의를 받아놓고 거부하면 사용자가 헛수고를 한 셈이 되므로, 쿨다운 검사가 약관 검사보다 앞서야 한다.
    @Test
    @Disabled("재가입 쿨다운 임시 해제 (2026-08-28) — 운영 배포 전 WithdrawnUser.REJOIN_COOLDOWN 복구와 함께 되살린다")
    void 재가입_차단은_약관_동의_검사보다_먼저_이뤄진다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(withdrawnUserRepository.findById(KAKAO_ID))
                .thenReturn(Optional.of(WithdrawnUser.of(KAKAO_ID, LocalDateTime.now().minusDays(1))));

        // consents 없이(=원래라면 CONSENT_REQUIRED) 호출해도 재가입 차단이 먼저 나와야 한다
        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.kakaoLogin(new KakaoLoginRequest("kakao-token", null, null, null)));

        assertEquals(ErrorCode.REJOIN_BLOCKED, e.getErrorCode());
    }

    // ⚠️ 임시 해제(2026-08-28) 확인용 — 쿨다운이 0이라 방금 탈퇴한 계정도 바로 다시 가입된다.
    //    운영 배포 전 REJOIN_COOLDOWN을 되돌릴 때 이 테스트는 지우고 위 @Disabled 3건을 살린다.
    @Test
    void 쿨다운_해제_상태에서는_방금_탈퇴해도_바로_재가입된다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(withdrawnUserRepository.findById(KAKAO_ID))
                .thenReturn(Optional.of(WithdrawnUser.of(KAKAO_ID, LocalDateTime.now())));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(jwtProvider.createToken(any(), any())).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", consents(false), null, null));

        assertTrue(response.isNewUser());
        verify(userRepository).save(any(User.class));
    }

    // 기존 회원 로그인은 탈퇴 이력과 무관해야 한다 (재가입 후 다시 탈퇴하기 전까지 이력이 남아 있을 수 있음)
    @Test
    void 이미_가입된_회원은_탈퇴_이력이_있어도_로그인된다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L, UserRole.USER)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", null, null, null));

        assertEquals("our-jwt", response.accessToken());
        verify(withdrawnUserRepository, never()).findById(any());
    }

    @Test
    @Disabled("재가입 쿨다운 임시 해제 (2026-08-28) — 운영 배포 전 WithdrawnUser.REJOIN_COOLDOWN 복구와 함께 되살린다")
    void 가입_여부_확인은_쿨다운_중이면_재가입_가능_시각을_알려준다() {
        LocalDateTime withdrawnAt = LocalDateTime.now().minusDays(2);
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(withdrawnUserRepository.findById(KAKAO_ID))
                .thenReturn(Optional.of(WithdrawnUser.of(KAKAO_ID, withdrawnAt)));

        KakaoCheckResponse response = authService.checkRegistered("kakao-token");

        assertFalse(response.registered());
        assertEquals(withdrawnAt.plusDays(7), response.rejoinableAt());
    }

    @Test
    void 가입_여부_확인은_쿨다운이_끝났으면_그냥_미가입으로_본다() {
        when(kakaoApiClient.getUserInfo("kakao-token")).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(withdrawnUserRepository.findById(KAKAO_ID))
                .thenReturn(Optional.of(WithdrawnUser.of(KAKAO_ID, LocalDateTime.now().minusDays(8))));

        KakaoCheckResponse response = authService.checkRegistered("kakao-token");

        assertFalse(response.registered());
        assertNull(response.rejoinableAt());
    }

    @Test
    void 가입_여부_확인에_유효하지_않은_카카오_토큰이면_예외가_전파된다() {
        when(kakaoApiClient.getUserInfo("bad-token"))
                .thenThrow(new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN));

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.checkRegistered("bad-token"));

        assertEquals(ErrorCode.INVALID_KAKAO_TOKEN, e.getErrorCode());
    }

    @Test
    void 카카오_토큰이_유효하지_않으면_예외가_전파된다() {
        when(kakaoApiClient.getUserInfo(anyString()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN));

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.kakaoLogin(new KakaoLoginRequest("bad-token", consents(false), null, null)));

        assertEquals(ErrorCode.INVALID_KAKAO_TOKEN, e.getErrorCode());
    }
}
