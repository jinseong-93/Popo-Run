package com.poporun.popo_run.user.service;

import com.poporun.popo_run.auth.service.KakaoApiClient;
import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import com.poporun.popo_run.favorite.repository.CourseFavoriteRepository;
import com.poporun.popo_run.notification.repository.NotificationRepository;
import com.poporun.popo_run.run.repository.RunningRecordRepository;
import com.poporun.popo_run.stamp.repository.UserStampRepository;
import com.poporun.popo_run.user.dto.DeviceResponse;
import com.poporun.popo_run.user.dto.DeviceUpdateRequest;
import com.poporun.popo_run.user.dto.NicknameCheckResponse;
import com.poporun.popo_run.user.dto.UserMeResponse;
import com.poporun.popo_run.user.dto.UserUpdateRequest;
import com.poporun.popo_run.user.entity.Device;
import com.poporun.popo_run.user.entity.User;
import com.poporun.popo_run.user.dto.UserWithdrawRequest;
import com.poporun.popo_run.user.dto.WithdrawalReasonResponse;
import com.poporun.popo_run.user.entity.WithdrawalFeedback;
import com.poporun.popo_run.user.entity.WithdrawalReason;
import com.poporun.popo_run.user.entity.WithdrawnUser;
import com.poporun.popo_run.user.repository.DeviceRepository;
import com.poporun.popo_run.user.repository.UserRepository;
import com.poporun.popo_run.user.repository.WithdrawalFeedbackRepository;
import com.poporun.popo_run.user.repository.WithdrawnUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.poporun.popo_run.common.s3.ImageS3Uploader;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ImageS3Uploader imageS3Uploader;
    private final DeviceRepository deviceRepository;
    private final CourseFavoriteRepository courseFavoriteRepository;
    private final RunningRecordRepository runningRecordRepository;
    private final UserStampRepository userStampRepository;
    private final KakaoApiClient kakaoApiClient;
    private final WithdrawnUserRepository withdrawnUserRepository;
    private final NotificationRepository notificationRepository;
    private final WithdrawalFeedbackRepository withdrawalFeedbackRepository;

    // 탈퇴 화면에 뿌릴 사유 목록. DB를 보지 않고 enum 선언 순서를 그대로 내려준다.
    public List<WithdrawalReasonResponse> getWithdrawalReasons() {
        return Arrays.stream(WithdrawalReason.values())
                .map(WithdrawalReasonResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UserMeResponse getMe(Long userId) {
        return userRepository.findById(userId)
                .map(UserMeResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    /**
     * 닉네임을 쓸 수 있는지 확인한다 (온보딩·프로필 수정 화면의 중복 확인 버튼용).
     *
     * <p>확인과 저장 사이에 남이 가져갈 수 있으므로 <b>이 결과만 믿으면 안 된다</b> —
     * 실제 방어는 {@code updateMe}의 검사와 DB 유니크 제약이다. 이건 UX용이다.
     */
    @Transactional(readOnly = true)
    public NicknameCheckResponse checkNickname(Long userId, String nickname) {
        if (nickname == null || nickname.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        String trimmed = nickname.trim();
        // 지금 내가 쓰는 닉네임을 그대로 확인하면 "사용 가능"이어야 한다 (수정 화면에서 안 바꾸는 경우)
        boolean available = !userRepository.existsByNicknameAndIdNot(trimmed, userId);
        return new NicknameCheckResponse(trimmed, available);
    }

    @Transactional
    public UserMeResponse updateMe(Long userId, UserUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        requireNicknameAvailable(userId, request.nickname());
        user.updateProfile(request.name(), request.email(), request.nickname());
        user.updateMarketingConsent(request.marketingAgreed());
        user.updatePushConsent(request.pushAgreed());
        user.updateCourseDeviationAlert(request.courseDeviationAlert());
        return UserMeResponse.from(user);
    }

    // 닉네임을 보냈고 남이 이미 쓰고 있으면 409. 안 보냈으면(null·공백) 변경 대상이 아니라 통과.
    private void requireNicknameAvailable(Long userId, String nickname) {
        if (nickname == null || nickname.isBlank()) {
            return;
        }
        if (userRepository.existsByNicknameAndIdNot(nickname.trim(), userId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_NICKNAME);
        }
    }

    /**
     * 푸시 알림용 디바이스 정보를 등록하거나 갱신한다 (없으면 insert, 있으면 update).
     *
     * <p>회원당 한 대만 보관한다 — 마지막으로 등록한 기기로 푸시를 보낸다. 여러 기기를 동시에
     * 지원하려면 토큰 단위로 행을 나눠야 하는데, 지금은 그럴 요구가 없다.
     *
     * <p>FCM 토큰은 앱 재설치·데이터 삭제·장기 미사용으로 <b>수시로 바뀐다</b>. 앱은 토큰이
     * 재발급될 때마다 이 API를 불러야 죽은 토큰으로 푸시를 보내지 않는다.
     */
    @Transactional
    public DeviceResponse updateDevice(Long userId, DeviceUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        Device device = deviceRepository.findByUserId(userId).orElse(null);
        if (device == null) {
            Device saved = deviceRepository.save(Device.builder()
                    .user(user)
                    .token(request.deviceToken())
                    .os(request.deviceOs())
                    .build());
            return DeviceResponse.of(saved, true);
        }
        device.updateToken(request.deviceToken(), request.deviceOs());
        return DeviceResponse.of(device, false);
    }

    @Transactional
    public UserMeResponse updateProfileImage(Long userId, MultipartFile image) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        String oldImageUrl = user.getProfileImage();
        String newImageUrl = imageS3Uploader.upload("profile/" + userId, image);
        user.updateProfileImage(newImageUrl);
        // 교체된 기존 이미지는 S3에서 정리 (우리 버킷 URL일 때만, 실패해도 무시)
        imageS3Uploader.deleteIfOwned(oldImageUrl);
        return UserMeResponse.from(user);
    }

    // 회원 탈퇴 — 개인정보 파기 원칙에 따라 완전 삭제. 자식 데이터를 먼저 지운 뒤 계정 삭제.
    @Transactional
    public void deleteMe(Long userId, UserWithdrawRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        // devices는 user_id FK 제약이 있어 유저보다 먼저 삭제해야 함. 즐겨찾기·러닝 기록도 함께 정리.
        deviceRepository.deleteByUserId(userId);
        courseFavoriteRepository.deleteByUserId(userId);
        runningRecordRepository.deleteByUserId(userId);
        userStampRepository.deleteByUserId(userId);
        notificationRepository.deleteByUserId(userId);
        // 프로필 이미지가 우리 S3에 있으면 정리 (카카오 등 외부 URL은 무시, 실패해도 탈퇴는 진행)
        imageS3Uploader.deleteIfOwned(user.getProfileImage());
        // 탈퇴 사유 기록 — 개인 식별자 없이 통계용으로만 남는다 (계정 삭제와 무관하게 보존)
        withdrawalFeedbackRepository.save(
                WithdrawalFeedback.of(request.reason(), request.detail(), LocalDateTime.now()));
        // 카카오 '연결된 서비스' 목록에서도 제거 (실패해도 탈퇴는 진행)
        kakaoApiClient.unlink(user.getKakaoId());
        // 재가입 제한(7일)용 이력 — 카카오 회원번호와 탈퇴 시각만 남긴다. 쿨다운이 끝나면 배치가 지운다.
        withdrawnUserRepository.save(WithdrawnUser.of(user.getKakaoId(), LocalDateTime.now()));
        userRepository.delete(user);
    }
}
