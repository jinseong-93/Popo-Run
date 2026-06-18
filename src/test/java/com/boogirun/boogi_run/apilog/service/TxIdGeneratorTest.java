package com.boogirun.boogi_run.apilog.service;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TxIdGeneratorTest {

    @Test
    void 형식은_yyyyMMddHHmmss_하이픈_4자리이다() {
        String txId = new TxIdGenerator().next();
        assertTrue(txId.matches("\\d{14}-\\d{4}"), "형식 불일치: " + txId);
    }

    @Test
    void 같은_초_내_연속_호출은_서로_다른_ID를_받는다() {
        TxIdGenerator generator = new TxIdGenerator();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            ids.add(generator.next());
        }
        assertEquals(1000, ids.size(), "중복 ID 발생");
    }
}
