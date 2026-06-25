package com.boogirun.boogi_run.wellness;

import java.util.Arrays;

// 웰니스 테마 코드 → 한글명 매핑 (응답 표시용)
public enum WellnessTheme {

    EX050100("온천/사우나/스파"),
    EX050200("찜질방"),
    EX050300("한방 체험"),
    EX050400("힐링 명상"),
    EX050500("뷰티 스파"),
    EX050600("기타 웰니스"),
    EX050700("자연 치유");

    private final String displayName;

    WellnessTheme(String displayName) {
        this.displayName = displayName;
    }

    // 코드에 해당하는 한글명, 알 수 없는 코드면 null
    public static String nameOf(String code) {
        return Arrays.stream(values())
                .filter(t -> t.name().equals(code))
                .map(t -> t.displayName)
                .findFirst()
                .orElse(null);
    }
}
