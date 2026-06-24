package com.boogirun.boogi_run.course.repository;

import com.boogirun.boogi_run.course.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, String> {
}
