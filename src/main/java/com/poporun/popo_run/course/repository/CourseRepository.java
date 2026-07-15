package com.poporun.popo_run.course.repository;

import com.poporun.popo_run.course.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, String> {
}
