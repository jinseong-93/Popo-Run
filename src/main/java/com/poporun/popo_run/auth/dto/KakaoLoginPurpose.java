package com.poporun.popo_run.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 카카오 웹 로그인의 용도. 용도마다 카카오 콘솔에 등록된 redirect_uri가 다르다.
 *
 * <p>카카오는 토큰 교환 시 redirect_uri가 인가 요청 때와 정확히 일치해야 하므로,
 * 인가 URL 생성과 토큰 교환이 반드시 같은 용도로 호출돼야 한다.
 */
@Schema(description = "웹 로그인 용도 (생략 시 BACKOFFICE)")
public enum KakaoLoginPurpose {

    // 공지·이벤트 관리 화면 (/backoffice/)
    BACKOFFICE,

    // 회원 탈퇴 페이지 (/withdraw/) — 앱 설치 없이 계정을 삭제할 수 있어야 한다는 스토어 요건
    WITHDRAW
}
