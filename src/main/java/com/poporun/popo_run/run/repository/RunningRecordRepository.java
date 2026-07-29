package com.poporun.popo_run.run.repository;

import com.poporun.popo_run.run.entity.RunningRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RunningRecordRepository extends JpaRepository<RunningRecord, Long> {

    List<RunningRecord> findByUserIdOrderByStartedAtDesc(Long userId);

    Optional<RunningRecord> findByIdAndUserId(Long id, Long userId);

    void deleteByUserId(Long userId);
}
