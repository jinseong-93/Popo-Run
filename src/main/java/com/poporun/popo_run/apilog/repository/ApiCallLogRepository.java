package com.poporun.popo_run.apilog.repository;

import com.poporun.popo_run.apilog.entity.ApiCallLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApiCallLogRepository extends JpaRepository<ApiCallLog, String> {
}
