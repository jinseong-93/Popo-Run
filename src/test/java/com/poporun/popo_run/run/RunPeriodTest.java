package com.poporun.popo_run.run;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

// 앱이 보내는 세 형식 — 2026(연) · 202608(월) · 20260823~20260830(기간)
class RunPeriodTest {

    @Test
    void 연_필터는_그_해_전체를_범위로_잡는다() {
        RunPeriod period = RunPeriod.parse("2026");

        assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), period.from());
        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), period.toExclusive());
    }

    @Test
    void 월_필터는_그_달_전체를_범위로_잡는다() {
        RunPeriod period = RunPeriod.parse("202608");

        assertEquals(LocalDateTime.of(2026, 8, 1, 0, 0), period.from());
        assertEquals(LocalDateTime.of(2026, 9, 1, 0, 0), period.toExclusive());
    }

    @Test
    void 십이월_필터는_다음_해_일월로_넘어간다() {
        RunPeriod period = RunPeriod.parse("202612");

        assertEquals(LocalDateTime.of(2027, 1, 1, 0, 0), period.toExclusive());
    }

    // 끝을 종료일 다음 날 0시로 잡아야 종료일 당일 기록이 빠지지 않는다
    @Test
    void 기간_필터는_종료일_당일까지_포함한다() {
        RunPeriod period = RunPeriod.parse("20260823~20260830");

        assertEquals(LocalDateTime.of(2026, 8, 23, 0, 0), period.from());
        assertEquals(LocalDateTime.of(2026, 8, 31, 0, 0), period.toExclusive());
    }

    @Test
    void 하루짜리_기간도_그_날_전체를_포함한다() {
        RunPeriod period = RunPeriod.parse("20260823~20260823");

        assertEquals(LocalDateTime.of(2026, 8, 23, 0, 0), period.from());
        assertEquals(LocalDateTime.of(2026, 8, 24, 0, 0), period.toExclusive());
    }

    @Test
    void 필터가_없으면_null이다() {
        assertNull(RunPeriod.parse(null));
        assertNull(RunPeriod.parse(""));
        assertNull(RunPeriod.parse("  "));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "26",                    // 자리수 부족
            "20260",                 // 연도도 월도 아님
            "2026-08",               // 구분자 있는 형식
            "202613",                // 13월
            "20260231~20260301",     // 2월 31일
            "20260830~20260823",     // 끝이 시작보다 앞
            "20260823~",             // 끝 누락
            "20260823~2026083",      // 자리수 부족
            "abcd"
    })
    void 형식이_맞지_않으면_INVALID_INPUT_예외가_발생한다(String period) {
        BusinessException e = assertThrows(BusinessException.class, () -> RunPeriod.parse(period));

        assertEquals(ErrorCode.INVALID_INPUT, e.getErrorCode());
    }
}
