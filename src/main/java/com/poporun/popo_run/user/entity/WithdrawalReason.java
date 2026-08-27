package com.poporun.popo_run.user.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 탈퇴 사유. 화면 문구는 앱·웹이 갖고 있고 서버는 코드만 저장한다.
 *
 * <p>고정된 6개라 테이블이 아닌 enum으로 둔다 — 조인이 없고 코드에서 분기할 수 있다.
 * 문구를 배포 없이 바꿔야 할 일이 생기면 그때 마스터 테이블로 옮긴다.
 */
@Schema(description = "탈퇴 사유")
public enum WithdrawalReason {

    NOT_USING_OFTEN,      // 앱을 자주 사용하지 않아요
    MISSING_FEATURE,      // 원하는 기능이 없어요
    INACCURATE_TRACKING,  // GPS·기록 측정이 부정확해요
    USING_OTHER_APP,      // 다른 러닝 앱을 사용하게 됐어요
    TOO_MANY_BUGS,        // 앱 오류·버그가 자주 발생해요
    OTHER                 // 기타 (직접 입력)
}
