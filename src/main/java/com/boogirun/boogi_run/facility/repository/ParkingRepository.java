package com.boogirun.boogi_run.facility.repository;

import com.boogirun.boogi_run.facility.entity.Parking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ParkingRepository extends JpaRepository<Parking, Long> {

    // 해당 구간이 매칭 집합에 포함된 주차장 (한 주차장이 여러 구간에 매칭될 수 있음)
    @Query("SELECT p FROM Parking p JOIN p.sectionIds s WHERE s = :sectionId")
    List<Parking> findBySectionId(@Param("sectionId") String sectionId);
}
