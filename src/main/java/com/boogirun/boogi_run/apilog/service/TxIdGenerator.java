package com.boogirun.boogi_run.apilog.service;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

// 트랜잭션ID 생성: yyyyMMddHHmmss + 같은 초 안의 일련번호 (동시 요청 PK 충돌 방지)
@Component
public class TxIdGenerator {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private String lastSecond = "";
    private int sequence = 0;

    public synchronized String next() {
        String second = LocalDateTime.now().format(FORMATTER);
        if (second.equals(lastSecond)) {
            sequence++;
        } else {
            lastSecond = second;
            sequence = 0;
        }
        return String.format("%s-%04d", second, sequence);
    }
}
