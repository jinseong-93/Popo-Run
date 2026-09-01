package com.poporun.popo_run.run;

import com.poporun.popo_run.common.exception.BusinessException;
import com.poporun.popo_run.common.exception.ErrorCode;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;

/**
 * 러닝 기록 조회의 기간 필터.
 *
 * <p>앱이 보내는 세 가지 형식을 조회 범위 <b>[from, toExclusive)</b>로 바꾼다.
 * <ul>
 *   <li>{@code 2026} — 그 해 전체</li>
 *   <li>{@code 202608} — 그 달 전체</li>
 *   <li>{@code 20260823~20260830} — 그 기간 (양끝 날짜 포함)</li>
 * </ul>
 * 끝을 다음 날 0시로 잡아 종료일 당일 기록이 빠지지 않게 한다.
 */
public record RunPeriod(LocalDateTime from, LocalDateTime toExclusive) {

    private static final String RANGE_SEPARATOR = "~";

    // 필터가 없으면(null·공백) null을 반환한다 — 전체 조회
    public static RunPeriod parse(String period) {
        if (period == null || period.isBlank()) {
            return null;
        }
        String value = period.trim();
        try {
            if (value.contains(RANGE_SEPARATOR)) {
                return range(value);
            }
            return switch (value.length()) {
                case 4 -> year(value);
                case 6 -> month(value);
                default -> throw new BusinessException(ErrorCode.INVALID_INPUT);
            };
        } catch (DateTimeException | NumberFormatException e) {
            // 202613(13월), 20260231(2월 31일)처럼 형식은 맞지만 존재하지 않는 날짜
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private static RunPeriod year(String value) {
        LocalDate start = LocalDate.of(Integer.parseInt(value), 1, 1);
        return new RunPeriod(start.atStartOfDay(), start.plusYears(1).atStartOfDay());
    }

    private static RunPeriod month(String value) {
        YearMonth yearMonth = YearMonth.of(Integer.parseInt(value.substring(0, 4)),
                Integer.parseInt(value.substring(4)));
        return new RunPeriod(yearMonth.atDay(1).atStartOfDay(),
                yearMonth.plusMonths(1).atDay(1).atStartOfDay());
    }

    private static RunPeriod range(String value) {
        String[] parts = value.split(RANGE_SEPARATOR, -1);
        if (parts.length != 2 || parts[0].length() != 8 || parts[1].length() != 8) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        LocalDate start = date(parts[0]);
        LocalDate end = date(parts[1]);
        if (end.isBefore(start)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return new RunPeriod(start.atStartOfDay(), end.plusDays(1).atStartOfDay());
    }

    private static LocalDate date(String yyyymmdd) {
        return LocalDate.of(Integer.parseInt(yyyymmdd.substring(0, 4)),
                Integer.parseInt(yyyymmdd.substring(4, 6)),
                Integer.parseInt(yyyymmdd.substring(6)));
    }
}
