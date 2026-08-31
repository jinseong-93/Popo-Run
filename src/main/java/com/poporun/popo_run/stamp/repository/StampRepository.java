package com.poporun.popo_run.stamp.repository;

import com.poporun.popo_run.stamp.entity.Stamp;
import com.poporun.popo_run.stamp.entity.StampType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StampRepository extends JpaRepository<Stamp, Long> {

    Optional<Stamp> findByCode(String code);

    List<Stamp> findByType(StampType type);

    List<Stamp> findAllByOrderByTypeAscSectionIdAsc();
}
