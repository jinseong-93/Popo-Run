package com.poporun.popo_run.user.entity;

// 백오피스 접근 권한 — ADMIN 지정은 DB에서 직접 UPDATE (관리자 가입 절차 없음)
public enum UserRole {
    USER,
    ADMIN
}
