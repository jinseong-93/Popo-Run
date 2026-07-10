package com.boogirun.boogi_run.user.service;

import com.boogirun.boogi_run.common.exception.BusinessException;
import com.boogirun.boogi_run.common.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProfileImageS3UploaderTest {

    @Mock
    private S3Client s3Client;

    private ProfileImageS3Uploader uploader;

    @BeforeEach
    void setUp() {
        uploader = new ProfileImageS3Uploader(s3Client, "boogi-run-images", "ap-northeast-2");
    }

    @Test
    void 정상_업로드하면_버킷_URL을_반환한다() {
        MockMultipartFile image = new MockMultipartFile("image", "me.jpg", "image/jpeg", new byte[]{1, 2, 3});

        String url = uploader.upload(1L, image);

        ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(captor.capture(), any(RequestBody.class));
        PutObjectRequest request = captor.getValue();
        assertEquals("boogi-run-images", request.bucket());
        assertTrue(request.key().startsWith("profile/1/"));
        assertTrue(request.key().endsWith(".jpg"));
        assertEquals("https://boogi-run-images.s3.ap-northeast-2.amazonaws.com/" + request.key(), url);
    }

    @Test
    void 허용되지_않는_파일_타입이면_INVALID_IMAGE_FILE_예외가_발생한다() {
        MockMultipartFile file = new MockMultipartFile("image", "doc.pdf", "application/pdf", new byte[]{1});

        BusinessException e = assertThrows(BusinessException.class, () -> uploader.upload(1L, file));

        assertEquals(ErrorCode.INVALID_IMAGE_FILE, e.getErrorCode());
    }

    @Test
    void 빈_파일이면_INVALID_IMAGE_FILE_예외가_발생한다() {
        MockMultipartFile file = new MockMultipartFile("image", "me.jpg", "image/jpeg", new byte[]{});

        BusinessException e = assertThrows(BusinessException.class, () -> uploader.upload(1L, file));

        assertEquals(ErrorCode.INVALID_IMAGE_FILE, e.getErrorCode());
    }

    @Test
    void 우리_버킷_URL이면_S3_객체를_삭제한다() {
        uploader.deleteIfOwned("https://boogi-run-images.s3.ap-northeast-2.amazonaws.com/profile/1/old.jpg");

        ArgumentCaptor<DeleteObjectRequest> captor = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3Client).deleteObject(captor.capture());
        assertEquals("profile/1/old.jpg", captor.getValue().key());
    }

    @Test
    void 외부_URL이나_null이면_삭제하지_않는다() {
        uploader.deleteIfOwned("https://k.kakaocdn.net/dn/profile.jpg");
        uploader.deleteIfOwned(null);

        verify(s3Client, never()).deleteObject(any(DeleteObjectRequest.class));
    }
}
