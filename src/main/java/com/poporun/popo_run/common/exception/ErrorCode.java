package com.poporun.popo_run.common.exception;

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
    CONSENT_REQUIRED(400, "필수 약관에 동의해야 가입할 수 있습니다."),
    NOT_A_MEMBER(400, "가입된 회원이 아닙니다. 앱에서 먼저 가입해주세요."),
    REJOIN_BLOCKED(400, "탈퇴 후 7일이 지나야 다시 가입할 수 있습니다."),
    KAKAO_WEB_LOGIN_NOT_CONFIGURED(503, "카카오 웹 로그인이 설정되지 않았습니다. 관리자에게 문의해주세요."),

    // 회원
    DUPLICATE_NICKNAME(409, "이미 사용 중인 닉네임입니다."),

    // 외부 API
    EXTERNAL_API_ERROR(503, "외부 데이터를 불러올 수 없습니다. 잠시 후 다시 시도해주세요."),

    // 이미지 업로드
    INVALID_IMAGE_FILE(400, "지원하지 않는 이미지 파일입니다. (jpg·png·webp, 최대 5MB)"),
    IMAGE_UPLOAD_FAILED(503, "이미지 업로드에 실패했습니다. 잠시 후 다시 시도해주세요.");

    private final int status;
    private final String message;
}
