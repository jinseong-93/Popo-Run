package com.poporun.popo_run.pharmacy.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.util.StringUtils;

/**
 * 하루치 영업시간 ("0900" ~ "1800").
 *
 * <p>원본에 시간이 없으면 둘 다 null이다. <b>휴무와 정보 없음을 구분하지 못한다</b> —
 * 원본이 휴무를 명시하지 않고 그냥 필드를 비워 보내기 때문이다. 그래서 없을 때는
 * "쉰다"가 아니라 "정보 없음"으로 다뤄야 한다.
 */
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BusinessHour {

    @Column(length = 4)
    private String start;

    @Column(length = 4)
    private String end;

    private BusinessHour(String start, String end) {
        this.start = start;
        this.end = end;
    }

    // 시작·종료가 모두 유효한 4자리 시각일 때만 값을 만든다 (한쪽만 있으면 쓸 수 없는 정보)
    public static BusinessHour of(String start, String end) {
        String s = normalize(start);
        String e = normalize(end);
        return (s == null || e == null) ? new BusinessHour(null, null) : new BusinessHour(s, e);
    }

    public boolean isPresent() {
        return start != null && end != null;
    }

    // JSON에서 종료시각이 숫자(1800)로 와 앞자리 0이 사라지는 경우가 있어 4자리로 맞춘다
    private static String normalize(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String v = value.trim();
        if (!v.matches("[0-9]{1,4}")) {
            return null;
        }
        return "0".repeat(4 - v.length()) + v;
    }
}
