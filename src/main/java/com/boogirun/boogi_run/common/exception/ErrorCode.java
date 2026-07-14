package com.boogirun.boogi_run.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // 공통
    INVALID_INPUT(400, "잘못된 입력입니다."),
    NOT_FOUND(404, "리소스를 찾을 수 없습니다."),
    INTERNAL_ERROR(500, "서버 오류가 발생했습니다."),

    // 인증
    UNAUTHORIZED(401, "인증이 필요합니다."),
    FORBIDDEN(403, "권한이 없습니다."),
    INVALID_KAKAO_TOKEN(401, "유효하지 않은 카카오 토큰입니다."),
    INVALID_TEST_LOGIN_SECRET(401, "유효하지 않은 테스트 로그인 코드입니다."),

    // 외부 API
    EXTERNAL_API_ERROR(503, "외부 데이터를 불러올 수 없습니다. 잠시 후 다시 시도해주세요."),

    // 이미지 업로드
    INVALID_IMAGE_FILE(400, "지원하지 않는 이미지 파일입니다. (jpg·png·webp, 최대 5MB)"),
    IMAGE_UPLOAD_FAILED(503, "이미지 업로드에 실패했습니다. 잠시 후 다시 시도해주세요.");

    private final int status;
    private final String message;
}
