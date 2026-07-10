package com.boogirun.boogi_run.user.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

/**
 * 프로필 이미지를 S3에 업로드/삭제하는 클라이언트.
 * 키 구조: profile/{userId}/{uuid}.{ext}
 */
@Slf4j
@Component
public class ProfileImageS3Uploader {

    // 허용 이미지 타입 → 확장자 (확장자는 파일명이 아니라 Content-Type 기준으로 결정)
    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private final S3Client s3Client;
    private final String bucket;
    private final String urlPrefix;

    public ProfileImageS3Uploader(S3Client s3Client,
                                  @Value("${aws.s3.bucket}") String bucket,
                                  @Value("${aws.region}") String region) {
        this.s3Client = s3Client;
        this.bucket = bucket;
        this.urlPrefix = "https://" + bucket + ".s3." + region + ".amazonaws.com/";
    }

    public String upload(Long userId, MultipartFile image) {
        if (image == null || image.isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_IMAGE_FILE);
        }
        String ext = ALLOWED_TYPES.get(image.getContentType());
        if (ext == null) {
            throw new BusinessException(ErrorCode.INVALID_IMAGE_FILE);
        }
        String key = "profile/" + userId + "/" + UUID.randomUUID() + "." + ext;
        try {
            s3Client.putObject(PutObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .contentType(image.getContentType())
                            .build(),
                    RequestBody.fromBytes(image.getBytes()));
        } catch (IOException | RuntimeException e) {
            log.error("S3 프로필 이미지 업로드 실패: userId={}", userId, e);
            throw new BusinessException(ErrorCode.IMAGE_UPLOAD_FAILED);
        }
        return urlPrefix + key;
    }

    /**
     * 우리 버킷의 이미지만 삭제한다 (카카오 CDN 등 외부 URL은 무시).
     * 삭제 실패는 로그만 남기고 넘어감 — 새 이미지 반영이 우선이고, 고아 객체는 치명적이지 않음.
     */
    public void deleteIfOwned(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith(urlPrefix)) {
            return;
        }
        String key = imageUrl.substring(urlPrefix.length());
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
        } catch (RuntimeException e) {
            log.warn("S3 기존 프로필 이미지 삭제 실패 (무시): key={}", key, e);
        }
    }
}
