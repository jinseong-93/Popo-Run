package com.poporun.popo_run.user.repository;

import com.poporun.popo_run.user.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DeviceRepository extends JpaRepository<Device, Long> {

    Optional<Device> findByUserId(Long userId);

    void deleteByUserId(Long userId);
}
