package com.boogirun.boogi_run.weather.repository;

import com.boogirun.boogi_run.weather.entity.WeatherForecast;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WeatherForecastRepository extends JpaRepository<WeatherForecast, Long> {

    Optional<WeatherForecast> findByNxAndNy(int nx, int ny);
}
