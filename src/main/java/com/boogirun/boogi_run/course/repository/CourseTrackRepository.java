package com.boogirun.boogi_run.course.repository;

import com.boogirun.boogi_run.course.entity.CourseTrack;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseTrackRepository extends JpaRepository<CourseTrack, String> {
}
