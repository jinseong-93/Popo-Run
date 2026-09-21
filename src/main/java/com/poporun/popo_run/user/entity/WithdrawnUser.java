package com.poporun.popo_run.user.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 탈퇴 이력 — 재가입 제한(쿨다운)에만 쓰인다.
 *
 * <p>탈퇴 시 users 행은 지금처럼 완전 삭제하고, 여기에는 <b>카카오 회원번호와 탈퇴 시각만</b> 남긴다.
 * 닉네임·이메일·프로필·기록은 남기지 않는다. 쿨다운이 끝나면 이 행도 배치가 지우므로
 * 탈퇴 회원의 식별자를 영구 보유하지 않는다.
 */
@Entity
@Table(name = "withdrawn_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WithdrawnUser {

    // 탈퇴 후 이 기간이 지나야 다시 가입할 수 있다.
    // 2026-08-28~09-11 테스트 배포 기간 동안 0으로 임시 해제했다가 운영 배포 전 복구.
    public static final Duration REJOIN_COOLDOWN = Duration.ofDays(7);

    // 카카오 회원번호 — 연결 끊기(unlink) 후 재로그인해도 같은 값이 부여되므로 재가입을 식별할 수 있다.
    @Id
    @Column(name = "kakao_id")
    private Long kakaoId;

    @Column(nullable = false)
    private LocalDateTime withdrawnAt;

    private WithdrawnUser(Long kakaoId, LocalDateTime withdrawnAt) {
        this.kakaoId = kakaoId;
        this.withdrawnAt = withdrawnAt;
    }

    // 같은 사람이 재가입 후 다시 탈퇴하면 탈퇴 시각을 갱신해야 하므로 PK를 카카오 회원번호로 두고 덮어쓴다
    public static WithdrawnUser of(Long kakaoId, LocalDateTime withdrawnAt) {
        return new WithdrawnUser(kakaoId, withdrawnAt);
    }

    // 재가입 가능해지는 시각
    public LocalDateTime rejoinableAt() {
        return withdrawnAt.plus(REJOIN_COOLDOWN);
    }

    public boolean isBlockedAt(LocalDateTime now) {
        return now.isBefore(rejoinableAt());
    }
}
