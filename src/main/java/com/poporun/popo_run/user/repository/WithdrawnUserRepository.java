package com.poporun.popo_run.user.repository;

import com.poporun.popo_run.user.entity.WithdrawnUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface WithdrawnUserRepository extends JpaRepository<WithdrawnUser, Long> {

    // 쿨다운이 끝난 이력 정리 (일일 배치) — 탈퇴 회원 식별자를 계속 들고 있지 않기 위함
    int deleteByWithdrawnAtBefore(LocalDateTime threshold);
}
