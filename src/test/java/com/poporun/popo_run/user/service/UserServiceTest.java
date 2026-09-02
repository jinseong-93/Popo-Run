package com.poporun.popo_run.user.service;

import com.poporun.popo_run.auth.service.KakaoApiClient;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.s3.ImageS3Uploader;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.favorite.repository.CourseFavoriteRepository;
import com.poporun.popo_run.run.repository.RunningRecordRepository;
import com.poporun.popo_run.user.dto.DeviceResponse;
import com.poporun.popo_run.user.dto.DeviceUpdateRequest;
import com.poporun.popo_run.user.dto.NicknameCheckResponse;
import com.poporun.popo_run.user.dto.UserMeResponse;
import com.poporun.popo_run.user.dto.UserUpdateRequest;
import com.poporun.popo_run.user.dto.UserWithdrawRequest;
import com.poporun.popo_run.user.dto.WithdrawalReasonResponse;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.DeviceOs;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.entity.WithdrawalFeedback;
import com.poporun.popo_run.user.entity.WithdrawalReason;
import com.poporun.popo_run.user.entity.WithdrawnUser;
import com.poporun.popo_run.user.repository.DeviceRepository;
import com.poporun.popo_run.user.repository.UserRepository;
import com.poporun.popo_run.user.repository.WithdrawalFeedbackRepository;
import com.poporun.popo_run.user.repository.WithdrawnUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private ImageS3Uploader imageS3Uploader;

    @Mock
    private DeviceRepository deviceRepository;

    @Mock
    private CourseFavoriteRepository courseFavoriteRepository;

    @Mock
    private RunningRecordRepository runningRecordRepository;

    @Mock
    private com.poporun.popo_run.stamp.repository.UserStampRepository userStampRepository;

    @Mock
    private WithdrawnUserRepository withdrawnUserRepository;

    @Mock
    private WithdrawalFeedbackRepository withdrawalFeedbackRepository;

    @Mock
    private com.poporun.popo_run.notification.repository.NotificationRepository notificationRepository;

    @Mock
    private KakaoApiClient kakaoApiClient;

    @InjectMocks
    private UserService userService;

    private UserWithdrawRequest withdrawRequest() {
        return new UserWithdrawRequest(WithdrawalReason.NOT_USING_OFTEN, null);
    }

    private User user() {
        User user = User.builder()
                .kakaoId(123456789L)
                .nickname("카카오닉네임")
                .email("kakao@example.com")
                .profileImage(null)
                .build();
        ReflectionTestUtils.setField(user, "id", 1L);
        return user;
    }

    // ── 디바이스 (푸시용) ────────────────────────────────────

    @Test
    void 디바이스가_없으면_새로_등록한다() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));
        when(deviceRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(deviceRepository.save(any(Device.class))).thenAnswer(inv -> inv.getArgument(0));

        DeviceResponse response = userService.updateDevice(1L,
                new DeviceUpdateRequest("fcm-token", DeviceOs.ANDROID));

        ArgumentCaptor<Device> captor = ArgumentCaptor.forClass(Device.class);
        verify(deviceRepository).save(captor.capture());
        assertEquals("fcm-token", captor.getValue().getToken());
        assertEquals(DeviceOs.ANDROID, captor.getValue().getOs());
        assertTrue(response.created());
    }

    // 행을 새로 만들지 않고 기존 행을 갱신한다 (회원당 한 대만 보관)
    @Test
    void 디바이스가_있으면_토큰과_OS를_갱신한다() {
        User user = user();
        Device device = Device.builder().user(user).token("old-token").os(DeviceOs.ANDROID).build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(deviceRepository.findByUserId(1L)).thenReturn(Optional.of(device));

        DeviceResponse response = userService.updateDevice(1L,
                new DeviceUpdateRequest("new-token", DeviceOs.IOS));

        assertEquals("new-token", device.getToken());
        assertEquals(DeviceOs.IOS, device.getOs());
        assertFalse(response.created());
        verify(deviceRepository, never()).save(any(Device.class));
    }

    @Test
    void 없는_회원의_디바이스를_갱신하면_404다() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class, () -> userService.updateDevice(99L,
                new DeviceUpdateRequest("fcm-token", DeviceOs.ANDROID)));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
        verify(deviceRepository, never()).save(any(Device.class));
    }

    // ── 닉네임 중복 ──────────────────────────────────────────

    @Test
    void 남이_쓰는_닉네임이면_409로_막는다() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));
        when(userRepository.existsByNicknameAndIdNot("포포러너", 1L)).thenReturn(true);

        BusinessException e = assertThrows(BusinessException.class, () -> userService.updateMe(1L,
                new UserUpdateRequest(null, null, "포포러너", null, null, null)));

        assertEquals(ErrorCode.DUPLICATE_NICKNAME, e.getErrorCode());
    }

    // 앞뒤 공백은 저장 전에 떼어낸다 — " 러너"와 "러너"가 다른 닉네임이 되면 안 된다
    @Test
    void 닉네임_앞뒤_공백은_제거하고_검사도_그_값으로_한다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userRepository.existsByNicknameAndIdNot("포포러너", 1L)).thenReturn(false);

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest(null, null, "  포포러너  ", null, null, null));

        assertEquals("포포러너", response.nickname());
    }

    @Test
    void 닉네임_중복확인은_사용_가능_여부와_다듬은_값을_반환한다() {
        when(userRepository.existsByNicknameAndIdNot("포포러너", 1L)).thenReturn(false);

        NicknameCheckResponse response = userService.checkNickname(1L, "  포포러너 ");

        assertEquals("포포러너", response.nickname());
        assertTrue(response.available());
    }

    // 수정 화면에서 닉네임을 안 바꾸고 확인을 눌러도 "사용 가능"이어야 한다
    @Test
    void 내가_쓰는_닉네임은_사용_가능으로_본다() {
        when(userRepository.existsByNicknameAndIdNot("카카오닉네임", 1L)).thenReturn(false);

        assertTrue(userService.checkNickname(1L, "카카오닉네임").available());
    }

    @Test
    void 빈_닉네임으로_중복확인하면_400이다() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.checkNickname(1L, "   "));

        assertEquals(ErrorCode.INVALID_INPUT, e.getErrorCode());
    }

    // ── 프로필 수정 ──────────────────────────────────────────

    @Test
    void 세_필드를_모두_보내면_모두_갱신된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest("홍길동", "new@example.com", "포포러너", null, null, null));

        assertEquals("홍길동", response.name());
        assertEquals("new@example.com", response.email());
        assertEquals("포포러너", response.nickname());
    }

    @Test
    void 보낸_필드만_갱신되고_나머지는_유지된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest(null, null, "포포러너", null, null, null));

        assertEquals("포포러너", response.nickname());
        assertEquals("kakao@example.com", response.email());
        assertNull(response.name());
    }

    @Test
    void 빈_문자열은_무시된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest("홍길동", " ", "", null, null, null));

        assertEquals("홍길동", response.name());
        assertEquals("kakao@example.com", response.email());
        assertEquals("카카오닉네임", response.nickname());
    }

    @Test
    void 마케팅_동의를_보내면_동의_여부가_갱신된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertTrue(userService.updateMe(1L,
                new UserUpdateRequest(null, null, null, true, null, null)).marketingAgreed());
        assertFalse(userService.updateMe(1L,
                new UserUpdateRequest(null, null, null, false, null, null)).marketingAgreed());
    }

    @Test
    void 푸시_동의를_보내면_동의_여부가_갱신된다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertTrue(userService.updateMe(1L,
                new UserUpdateRequest(null, null, null, null, true, null)).pushAgreed());
        assertFalse(userService.updateMe(1L,
                new UserUpdateRequest(null, null, null, null, false, null)).pushAgreed());
    }

    @Test
    void 마케팅_동의를_안_보내면_기존_동의_상태가_유지된다() {
        User user = user();
        user.updateMarketingConsent(true);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserMeResponse response = userService.updateMe(1L,
                new UserUpdateRequest("홍길동", null, null, null, null, null));

        assertTrue(response.marketingAgreed());
    }

    @Test
    void 없는_유저면_NOT_FOUND_예외가_발생한다() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.updateMe(99L, new UserUpdateRequest("홍길동", null, null, null, null, null)));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 프로필_이미지를_업로드하면_URL이_교체되고_기존_이미지_삭제를_시도한다() {
        User user = user();
        user.updateProfileImage("https://k.kakaocdn.net/dn/old/profile.jpg");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        MultipartFile image = new MockMultipartFile("image", "me.jpg", "image/jpeg", new byte[]{1});
        when(imageS3Uploader.upload("profile/1", image))
                .thenReturn("https://runimages.s3.ap-northeast-2.amazonaws.com/profile/1/uuid.jpg");

        UserMeResponse response = userService.updateProfileImage(1L, image);

        assertEquals("https://runimages.s3.ap-northeast-2.amazonaws.com/profile/1/uuid.jpg",
                response.profileImage());
        verify(imageS3Uploader).deleteIfOwned("https://k.kakaocdn.net/dn/old/profile.jpg");
    }

    @Test
    void 프로필_이미지_업로드_시_없는_유저면_NOT_FOUND_예외가_발생한다() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());
        MultipartFile image = new MockMultipartFile("image", "me.jpg", "image/jpeg", new byte[]{1});

        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.updateProfileImage(99L, image));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
    }

    @Test
    void 회원_탈퇴시_자식데이터와_프로필이미지_계정을_삭제하고_카카오_연결을_끊는다() {
        User user = user();
        user.updateProfileImage("https://runimages.s3.ap-northeast-2.amazonaws.com/profile/1/uuid.jpg");
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.deleteMe(1L, withdrawRequest());

        verify(deviceRepository).deleteByUserId(1L);
        verify(courseFavoriteRepository).deleteByUserId(1L);
        verify(runningRecordRepository).deleteByUserId(1L);
        verify(userStampRepository).deleteByUserId(1L);
        verify(imageS3Uploader).deleteIfOwned("https://runimages.s3.ap-northeast-2.amazonaws.com/profile/1/uuid.jpg");
        verify(kakaoApiClient).unlink(123456789L);
        verify(userRepository).delete(user);
    }

    // 재가입 제한(7일)을 걸려면 탈퇴 사실이 남아야 한다. 남기는 건 카카오 회원번호와 시각뿐이다.
    @Test
    void 탈퇴_시_재가입_제한용_이력을_남긴다() {
        User user = user();
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        userService.deleteMe(1L, withdrawRequest());

        ArgumentCaptor<WithdrawnUser> captor = ArgumentCaptor.forClass(WithdrawnUser.class);
        verify(withdrawnUserRepository).save(captor.capture());
        assertEquals(123456789L, captor.getValue().getKakaoId());
        assertNotNull(captor.getValue().getWithdrawnAt());
    }

    // 앱이 문구를 하드코딩하지 않도록 코드·문구·입력칸 여부를 함께 내려준다
    @Test
    void 탈퇴_사유_목록은_선언_순서대로_문구와_함께_반환된다() {
        List<WithdrawalReasonResponse> reasons = userService.getWithdrawalReasons();

        assertEquals(6, reasons.size());
        assertEquals("NOT_USING_OFTEN", reasons.get(0).code());
        assertEquals("앱을 자주 사용하지 않아요", reasons.get(0).label());
        assertFalse(reasons.get(0).detailInput());
        // 기타는 마지막이고 직접 입력칸이 필요하다
        assertEquals("OTHER", reasons.get(5).code());
        assertTrue(reasons.get(5).detailInput());
    }

    // 목록의 code는 탈퇴 요청의 reason에 그대로 들어가야 한다
    @Test
    void 탈퇴_사유_목록의_코드는_실제_enum과_일치한다() {
        List<String> codes = userService.getWithdrawalReasons().stream()
                .map(WithdrawalReasonResponse::code)
                .toList();

        for (WithdrawalReason reason : WithdrawalReason.values()) {
            assertTrue(codes.contains(reason.name()));
        }
    }

    // 탈퇴 사유는 서비스 개선용 통계 자료 — 계정을 지워도 남는다
    @Test
    void 탈퇴_시_사유를_기록한다() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));

        userService.deleteMe(1L, new UserWithdrawRequest(WithdrawalReason.TOO_MANY_BUGS, null));

        ArgumentCaptor<WithdrawalFeedback> captor = ArgumentCaptor.forClass(WithdrawalFeedback.class);
        verify(withdrawalFeedbackRepository).save(captor.capture());
        assertEquals(WithdrawalReason.TOO_MANY_BUGS, captor.getValue().getReason());
        assertNotNull(captor.getValue().getWithdrawnAt());
    }

    @Test
    void 기타_사유면_직접_입력한_내용을_함께_남긴다() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));

        userService.deleteMe(1L, new UserWithdrawRequest(WithdrawalReason.OTHER, "  코스가 부산에만 있어요  "));

        ArgumentCaptor<WithdrawalFeedback> captor = ArgumentCaptor.forClass(WithdrawalFeedback.class);
        verify(withdrawalFeedbackRepository).save(captor.capture());
        assertEquals("코스가 부산에만 있어요", captor.getValue().getDetail());
    }

    // 기타가 아닌데 detail이 딸려 오면 버린다 — 화면에서 사유를 바꿔도 이전 입력이 남지 않게
    @Test
    void 기타가_아니면_직접_입력은_저장하지_않는다() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));

        userService.deleteMe(1L, new UserWithdrawRequest(WithdrawalReason.MISSING_FEATURE, "지워져야 할 내용"));

        ArgumentCaptor<WithdrawalFeedback> captor = ArgumentCaptor.forClass(WithdrawalFeedback.class);
        verify(withdrawalFeedbackRepository).save(captor.capture());
        assertNull(captor.getValue().getDetail());
    }

    // 기타를 골랐지만 아무것도 안 적어도 탈퇴는 막지 않는다 (통계에선 "기타(미기재)")
    @Test
    void 기타인데_입력이_비어도_탈퇴는_진행된다() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user()));

        userService.deleteMe(1L, new UserWithdrawRequest(WithdrawalReason.OTHER, "   "));

        ArgumentCaptor<WithdrawalFeedback> captor = ArgumentCaptor.forClass(WithdrawalFeedback.class);
        verify(withdrawalFeedbackRepository).save(captor.capture());
        assertNull(captor.getValue().getDetail());
        verify(userRepository).delete(any(User.class));
    }

    @Test
    void 탈퇴_시_없는_유저면_NOT_FOUND_예외가_발생하고_아무것도_삭제하지_않는다() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.deleteMe(99L, withdrawRequest()));

        assertEquals(ErrorCode.NOT_FOUND, e.getErrorCode());
        verify(deviceRepository, never()).deleteByUserId(any());
        verify(kakaoApiClient, never()).unlink(any());
        verify(userRepository, never()).delete(any());
    }
}
