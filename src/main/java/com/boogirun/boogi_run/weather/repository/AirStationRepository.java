package com.boogirun.boogi_run.weather.repository;

import com.boogirun.boogi_run.weather.entity.AirStation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AirStationRepository extends JpaRepository<AirStation, String> {
}
