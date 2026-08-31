package com.poporun.popo_run.pharmacy.repository;

import com.poporun.popo_run.pharmacy.entity.Pharmacy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PharmacyRepository extends JpaRepository<Pharmacy, Long> {

    // 해당 구간이 매칭 집합에 포함된 약국 (한 약국이 여러 구간에 매칭될 수 있음)
    @Query("SELECT p FROM Pharmacy p JOIN p.sectionIds s WHERE s = :sectionId")
    List<Pharmacy> findBySectionId(@Param("sectionId") String sectionId);
}
