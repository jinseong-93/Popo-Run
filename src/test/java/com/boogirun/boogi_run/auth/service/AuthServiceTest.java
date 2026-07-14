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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private KakaoApiClient kakaoApiClient;
    @Mock
    private UserRepository userRepository;
    @Mock
    private DeviceRepository deviceRepository;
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
        when(jwtProvider.createToken(1L)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", null, null));

        assertTrue(response.isNewUser());
        assertEquals(1L, response.userId());
        assertEquals("홍길동", response.nickname());
        assertEquals("our-jwt", response.accessToken());
        verify(userRepository).save(argThat(saved ->
                "runner@example.com".equals(saved.getEmail())));
    }

    @Test
    void 카카오_닉네임이_없으면_부기러너_4자리_난수로_저장된다() {
        KakaoUserResponse noProfile = new KakaoUserResponse(KAKAO_ID,
                new KakaoUserResponse.KakaoAccount(null, null));
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(noProfile);
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 1L);
            return saved;
        });
        when(jwtProvider.createToken(1L)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", null, null));

        assertTrue(response.nickname().matches("부기러너\\d{4}"));
    }

    @Test
    void 기존_유저는_재로그인_처리되고_isNewUser가_false다() {
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(existingUser()));
        when(jwtProvider.createToken(1L)).thenReturn("our-jwt");

        LoginResponse response = authService.kakaoLogin(
                new KakaoLoginRequest("kakao-token", null, null));

        assertFalse(response.isNewUser());
        assertEquals(1L, response.userId());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void 디바이스_토큰이_있으면_기존_디바이스를_갱신한다() {
        User user = existingUser();
        Device device = Device.builder().user(user).token("old-token").os(DeviceOs.ANDROID).build();
        when(kakaoApiClient.getUserInfo(anyString())).thenReturn(kakaoUser());
        when(userRepository.findByKakaoId(KAKAO_ID)).thenReturn(Optional.of(user));
        when(deviceRepository.findByUserId(1L)).thenReturn(Optional.of(device));
        when(jwtProvider.createToken(1L)).thenReturn("our-jwt");

        authService.kakaoLogin(new KakaoLoginRequest("kakao-token", "new-token", DeviceOs.IOS));

        assertEquals("new-token", device.getToken());
        assertEquals(DeviceOs.IOS, device.getOs());
        verify(deviceRepository, never()).save(any(Device.class));
    }

    @Test
    void 테스트_로그인_시크릿이_일치하면_테스트_계정으로_JWT가_발급된다() {
        ReflectionTestUtils.setField(authService, "testLoginSecret", "test-secret");
        when(userRepository.findByKakaoId(-1L)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 99L);
            return saved;
        });
        when(jwtProvider.createToken(99L)).thenReturn("test-jwt");

        LoginResponse response = authService.testLogin(new TestLoginRequest("test-secret"));

        assertTrue(response.isNewUser());
        assertEquals(99L, response.userId());
        assertEquals("테스트러너", response.nickname());
        assertEquals("test-jwt", response.accessToken());
        verify(userRepository).save(argThat(saved -> Long.valueOf(-1L).equals(saved.getKakaoId())));
    }

    @Test
    void 테스트_로그인_기존_테스트_계정이_있으면_재사용하고_isNewUser가_false다() {
        ReflectionTestUtils.setField(authService, "testLoginSecret", "test-secret");
        User testUser = User.builder().kakaoId(-1L).nickname("테스트러너").build();
        ReflectionTestUtils.setField(testUser, "id", 99L);
        when(userRepository.findByKakaoId(-1L)).thenReturn(Optional.of(testUser));
        when(jwtProvider.createToken(99L)).thenReturn("test-jwt");

        LoginResponse response = authService.testLogin(new TestLoginRequest("test-secret"));

        assertFalse(response.isNewUser());
        assertEquals(99L, response.userId());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void 테스트_로그인_시크릿이_틀리면_401_예외가_발생한다() {
        ReflectionTestUtils.setField(authService, "testLoginSecret", "test-secret");

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.testLogin(new TestLoginRequest("wrong-secret")));

        assertEquals(ErrorCode.INVALID_TEST_LOGIN_SECRET, e.getErrorCode());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void 테스트_로그인_시크릿이_미설정이면_어떤_값으로도_로그인할_수_없다() {
        ReflectionTestUtils.setField(authService, "testLoginSecret", "");

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.testLogin(new TestLoginRequest("")));

        assertEquals(ErrorCode.INVALID_TEST_LOGIN_SECRET, e.getErrorCode());
    }

    @Test
    void 카카오_토큰이_유효하지_않으면_예외가_전파된다() {
        when(kakaoApiClient.getUserInfo(anyString()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_KAKAO_TOKEN));

        BusinessException e = assertThrows(BusinessException.class,
                () -> authService.kakaoLogin(new KakaoLoginRequest("bad-token", null, null)));

        assertEquals(ErrorCode.INVALID_KAKAO_TOKEN, e.getErrorCode());
    }
}
