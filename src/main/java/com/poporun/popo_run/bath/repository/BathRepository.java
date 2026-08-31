package com.poporun.popo_run.bath.repository;

import com.poporun.popo_run.bath.entity.Bath;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BathRepository extends JpaRepository<Bath, Long> {

    // 해당 구간이 매칭 집합에 포함된 목욕장 (한 업소가 여러 구간에 매칭될 수 있음)
    @Query("SELECT b FROM Bath b JOIN b.sectionIds s WHERE s = :sectionId")
    List<Bath> findBySectionId(@Param("sectionId") String sectionId);
}
