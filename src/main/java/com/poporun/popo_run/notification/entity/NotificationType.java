package com.poporun.popo_run.notification.entity;

import io.swagger.v3.oas.annotations.media.Schema;

// 시스템 알림 종류. 러닝 중 알림(코스 이탈·1km 남음 등)은 앱이 직접 띄우므로 여기 없다.
@Schema(description = "알림 종류")
public enum NotificationType {

    NOTICE,   // 공지사항 등록
    EVENT,    // 이벤트 등록
    STAMP,    // 스탬프 획득 (스탬프 기능 구현 시 생성 로직 연결)
    SIGNUP    // 회원가입 완료
}
