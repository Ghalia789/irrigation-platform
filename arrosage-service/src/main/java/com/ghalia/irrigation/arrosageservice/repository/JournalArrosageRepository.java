package com.ghalia.irrigation.arrosageservice.repository;

import com.ghalia.irrigation.arrosageservice.model.JournalArrosage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalArrosageRepository extends JpaRepository<JournalArrosage, Long> {
    List<JournalArrosage> findByProgrammeId(Long programmeId);
}
