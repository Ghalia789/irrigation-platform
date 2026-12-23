package com.ghalia.irrigation.arrosageservice.repository;

import com.ghalia.irrigation.arrosageservice.model.DecisionArrosage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DecisionArrosageRepository extends JpaRepository<DecisionArrosage, Long> {
    List<DecisionArrosage> findByProgrammeIdOrderByDateDecisionDesc(Long programmeId);

    boolean existsByProgrammeIdAndMiseAJourMeteoId(Long programmeId, String miseAJourMeteoId);

    Optional<DecisionArrosage> findByProgrammeIdAndMiseAJourMeteoId(
            Long programmeId, String miseAJourMeteoId);
}
