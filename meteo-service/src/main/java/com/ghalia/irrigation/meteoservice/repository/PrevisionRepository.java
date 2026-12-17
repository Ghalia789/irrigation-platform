package com.ghalia.irrigation.meteoservice.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ghalia.irrigation.meteoservice.model.Prevision;

public interface PrevisionRepository extends JpaRepository<Prevision, Long>{
	
	List<Prevision> findByStationId(Long stationId);
	Optional<Prevision> findByStationIdAndDate(Long stationId, LocalDate date);
    List<Prevision> findByStationIdAndDateBetween(Long stationId, LocalDate from, LocalDate to);
    List<Prevision> findByStationIdAndDateGreaterThanEqual(Long stationId, LocalDate from);
    List<Prevision> findByStationIdAndDateLessThanEqual(Long stationId, LocalDate to);

}
