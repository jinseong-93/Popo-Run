package com.poporun.popo_run.course.repository;

import com.poporun.popo_run.course.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, String> {

    // 공공데이터 갱신 시 테스트 코스(T-)는 지우지 않기 위한 조건부 삭제.
    // 갈맷길 API 응답에 없는 코스라 통째로 지우면 매일 05시에 사라진다.
    void deleteBySectionIdNotLike(String pattern);

    // 앱 노출용 — enabled=false인 코스(예: 숨긴 테스트 코스)는 빼고 조회
    List<Course> findByEnabledTrue();
}
