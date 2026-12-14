package com.ghalia.irrigation.meteoservice.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ghalia.irrigation.meteoservice.model.StationMeteo;

public interface StationMeteoRepository extends JpaRepository<StationMeteo, Long>{

}
