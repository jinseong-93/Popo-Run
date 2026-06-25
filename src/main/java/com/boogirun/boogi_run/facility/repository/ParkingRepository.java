package com.boogirun.boogi_run.facility.repository;

import com.boogirun.boogi_run.facility.entity.Parking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingRepository extends JpaRepository<Parking, Long> {
}
