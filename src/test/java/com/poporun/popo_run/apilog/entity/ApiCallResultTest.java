package com.poporun.popo_run.apilog.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiCallResultTest {

    @ParameterizedTest
    @ValueSource(ints = {200, 201, 204, 301, 399})
    void _400_미만은_SUCCESS(int status) {
        assertEquals(ApiCallResult.SUCCESS, ApiCallResult.of(status));
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 404, 409, 500, 503})
    void _400_이상은_FAIL(int status) {
        assertEquals(ApiCallResult.FAIL, ApiCallResult.of(status));
    }

    @Test
    void 경계값_400은_FAIL_399는_SUCCESS() {
        assertEquals(ApiCallResult.FAIL, ApiCallResult.of(400));
        assertEquals(ApiCallResult.SUCCESS, ApiCallResult.of(399));
    }
}
