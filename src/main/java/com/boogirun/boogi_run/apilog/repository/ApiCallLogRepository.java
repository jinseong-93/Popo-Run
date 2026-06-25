package com.boogirun.boogi_run.apilog.repository;

import com.boogirun.boogi_run.apilog.entity.ApiCallLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiCallLogRepository extends JpaRepository<ApiCallLog, String> {
}
