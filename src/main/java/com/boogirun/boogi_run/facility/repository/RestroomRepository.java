package com.boogirun.boogi_run.facility.repository;

import com.boogirun.boogi_run.facility.entity.Restroom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RestroomRepository extends JpaRepository<Restroom, Long> {

    List<Restroom> findBySectionId(String sectionId);
}
