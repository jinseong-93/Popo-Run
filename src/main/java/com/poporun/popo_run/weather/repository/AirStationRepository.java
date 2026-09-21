package com.poporun.popo_run.weather.repository;

import com.poporun.popo_run.weather.entity.AirStation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AirStationRepository extends JpaRepository<AirStation, String> {
}
