package com.poporun.popo_run.user.repository;

import com.poporun.popo_run.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByKakaoId(Long kakaoId);

    // 대소문자 무시는 DB 콜레이션(utf8mb4_unicode_ci)이 처리하므로 쿼리에서 LOWER()를 쓰지 않는다
    // (쓰면 유니크 인덱스를 타지 못한다)
    boolean existsByNickname(String nickname);

    // 닉네임 변경 검사용 — 자기 자신은 중복으로 보지 않는다
    boolean existsByNicknameAndIdNot(String nickname, Long id);
}
