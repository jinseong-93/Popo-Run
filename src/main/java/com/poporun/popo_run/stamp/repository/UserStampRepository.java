package com.poporun.popo_run.stamp.repository;

import com.poporun.popo_run.stamp.entity.UserStamp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserStampRepository extends JpaRepository<UserStamp, Long> {

    boolean existsByUserIdAndStampId(Long userId, Long stampId);

    List<UserStamp> findByUserId(Long userId);

    // 회원 탈퇴 시 획득 이력 정리
    void deleteByUserId(Long userId);
}
