package com.boogirun.boogi_run.user.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import com.boogirun.boogi_run.user.dto.UserMeResponse;
import com.boogirun.boogi_run.user.dto.UserUpdateRequest;
import com.boogirun.boogi_run.user.entity.User;
import com.boogirun.boogi_run.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final ProfileImageS3Uploader profileImageS3Uploader;

    @Transactional(readOnly = true)
    public UserMeResponse getMe(Long userId) {
        return userRepository.findById(userId)
                .map(UserMeResponse::from)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
    }

    @Transactional
    public UserMeResponse updateMe(Long userId, UserUpdateRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        user.updateProfile(request.name(), request.email(), request.nickname());
        return UserMeResponse.from(user);
    }

    @Transactional
    public UserMeResponse updateProfileImage(Long userId, MultipartFile image) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));
        String oldImageUrl = user.getProfileImage();
        String newImageUrl = profileImageS3Uploader.upload(userId, image);
        user.updateProfileImage(newImageUrl);
        // 교체된 기존 이미지는 S3에서 정리 (우리 버킷 URL일 때만, 실패해도 무시)
        profileImageS3Uploader.deleteIfOwned(oldImageUrl);
        return UserMeResponse.from(user);
    }
}
