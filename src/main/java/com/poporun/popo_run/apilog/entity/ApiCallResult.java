package com.poporun.popo_run.apilog.entity;

// 호출 이력의 성공/실패 구분 (HTTP 상태코드 기준)
public enum ApiCallResult {
    SUCCESS,
    FAIL;

    public static ApiCallResult of(int statusCode) {
        return statusCode < 400 ? SUCCESS : FAIL;
    }
}
