package com.ghalia.irrigation.arrosageservice.mapper;

import com.ghalia.irrigation.arrosageservice.dto.DecisionResponse;
import com.ghalia.irrigation.arrosageservice.dto.JournalResponse;
import com.ghalia.irrigation.arrosageservice.dto.ProgrammeResponse;
import com.ghalia.irrigation.arrosageservice.model.DecisionArrosage;
import com.ghalia.irrigation.arrosageservice.model.JournalArrosage;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import org.springframework.stereotype.Component;

@Component
public class ArrosageMapper {
    public ProgrammeResponse toResponse(ProgrammeArrosage programme) {
        return new ProgrammeResponse(
                programme.getId(),
                programme.getParcelleId(),
                programme.getStationId(),
                programme.getDatePlanifiee(),
                programme.getDuree(),
                programme.getVolumePrevu(),
                programme.getStatut(),
                programme.isNonAjuste());
    }

    public JournalResponse toResponse(JournalArrosage journal) {
        return new JournalResponse(
                journal.getId(),
                journal.getProgramme().getId(),
                journal.getDateExecution(),
                journal.getVolumeReel(),
                journal.getRemarque());
    }

    public DecisionResponse toResponse(DecisionArrosage decision) {
        return new DecisionResponse(
                decision.getId(),
                decision.getProgramme().getId(),
                decision.getDateDecision(),
                decision.getType(),
                decision.getMotif(),
                decision.getVolumeAvant(),
                decision.getVolumeApres());
    }
}
