package com.boogirun.boogi_run.user.repository;

import com.boogirun.boogi_run.user.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {

    Optional<Device> findByUserId(Long userId);
}
