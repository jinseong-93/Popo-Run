package com.poporun.popo_run.user.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 탈퇴 사유. 화면에 표시할 문구까지 서버가 갖는다.
 *
 * <p>앱이 문구를 하드코딩하면 오타 하나를 고치는 데도 스토어 심사를 다시 받아야 하고,
 * 같은 문구가 앱·웹 탈퇴 페이지·명세에 흩어진다. {@code GET /users/withdrawal-reasons}로
 * 목록을 내려주고 <b>여기 한 곳만 고치면</b> 모든 화면에 반영되게 한다.
 *
 * <p>순서도 이 선언 순서를 그대로 따른다 — 화면에 보이는 차례가 곧 이 순서다.
 */
@Getter
@RequiredArgsConstructor
@Schema(description = "탈퇴 사유")
public enum WithdrawalReason {

    NOT_USING_OFTEN("앱을 자주 사용하지 않아요"),
    MISSING_FEATURE("원하는 기능이 없어요"),
    INACCURATE_TRACKING("GPS·기록 측정이 부정확해요"),
    USING_OTHER_APP("다른 러닝 앱을 사용하게 됐어요"),
    TOO_MANY_BUGS("앱 오류·버그가 자주 발생해요"),
    OTHER("기타 (직접 입력)");

    private final String label;

    // 기타만 직접 입력칸이 필요하다 — 앱이 코드를 비교하지 않고 이 값으로 분기할 수 있게 내려준다
    public boolean isDetailRequired() {
        return this == OTHER;
    }
}
