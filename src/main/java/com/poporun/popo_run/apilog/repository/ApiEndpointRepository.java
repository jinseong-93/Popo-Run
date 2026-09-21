package com.poporun.popo_run.apilog.repository;

import com.poporun.popo_run.apilog.entity.ApiEndpoint;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ApiEndpointRepository extends JpaRepository<ApiEndpoint, Long> {

    Optional<ApiEndpoint> findByHttpMethodAndPathPattern(String httpMethod, String pathPattern);
}
