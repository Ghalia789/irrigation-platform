package com.ghalia.irrigation.arrosageservice.repository;

import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import java.util.List;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProgrammeArrosageRepository extends JpaRepository<ProgrammeArrosage, Long> {
    List<ProgrammeArrosage> findByStatutIn(List<StatutProgramme> statuts);

    List<ProgrammeArrosage>
            findByStationIdAndDatePlanifieeGreaterThanEqualAndDatePlanifieeLessThanAndStatutIn(
                    Long stationId,
                    LocalDateTime from,
                    LocalDateTime to,
                    List<StatutProgramme> statuts);
}
