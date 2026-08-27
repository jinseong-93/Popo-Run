package com.poporun.popo_run.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 탈퇴 사유 기록 — 서비스 개선을 위한 통계 자료.
 *
 * <p><b>누가 썼는지는 저장하지 않는다.</b> userId·kakaoId가 없어 특정 개인과 연결되지 않으므로
 * 오래 보관해도 개인정보 문제가 없다. 재가입 제한용 {@link WithdrawnUser}와는 목적도 수명도 다르다
 * (그쪽은 7일 뒤 배치가 지운다).
 *
 * <p>집계는 {@code GROUP BY reason}으로 바로 뽑을 수 있다.
 */
@Entity
@Table(name = "withdrawal_feedback")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WithdrawalFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private WithdrawalReason reason;

    // OTHER일 때 직접 입력한 내용. 다른 사유면 null.
    @Column(length = 100)
    private String detail;

    @Column(nullable = false, updatable = false)
    private LocalDateTime withdrawnAt;

    private WithdrawalFeedback(WithdrawalReason reason, String detail, LocalDateTime withdrawnAt) {
        this.reason = reason;
        this.detail = detail;
        this.withdrawnAt = withdrawnAt;
    }

    // detail은 OTHER일 때만 남긴다 — 다른 사유에 딸려 온 값은 버린다
    public static WithdrawalFeedback of(WithdrawalReason reason, String detail, LocalDateTime withdrawnAt) {
        String kept = (reason == WithdrawalReason.OTHER && detail != null && !detail.isBlank())
                ? detail.trim()
                : null;
        return new WithdrawalFeedback(reason, kept, withdrawnAt);
    }
}
