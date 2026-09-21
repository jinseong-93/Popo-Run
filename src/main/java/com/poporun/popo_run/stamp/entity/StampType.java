package com.poporun.popo_run.stamp.entity;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 스탬프 종류.
 *
 * <p>지금은 구간 완주 하나뿐이지만, 거리·업적 등 다른 기준의 스탬프가 추가될 수 있어
 * 한 테이블에서 타입으로 구분한다(공지·이벤트를 {@code NoticeType}으로 나눈 것과 같은 방식).
 * 새 종류를 추가할 때 획득 이력({@code user_stamp})은 손대지 않아도 된다 — 스탬프 ID만 참조하기 때문.
 */
@Schema(description = "스탬프 종류")
public enum StampType {

    COMPLETION   // 갈맷길 구간 완주
}
