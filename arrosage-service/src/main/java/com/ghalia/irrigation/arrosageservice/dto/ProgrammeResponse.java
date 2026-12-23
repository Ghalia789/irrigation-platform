package com.ghalia.irrigation.arrosageservice.dto;

import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import java.time.LocalDateTime;

public record ProgrammeResponse(
        Long id,
        Long parcelleId,
        Long stationId,
        LocalDateTime datePlanifiee,
        int duree,
        double volumePrevu,
        StatutProgramme statut,
        boolean nonAjuste) {
}
