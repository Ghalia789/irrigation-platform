package com.ghalia.irrigation.arrosageservice.dto;

import com.ghalia.irrigation.arrosageservice.model.TypeDecision;
import java.time.LocalDateTime;

public record DecisionResponse(
        Long id,
        Long programmeId,
        LocalDateTime dateDecision,
        TypeDecision type,
        String motif,
        double volumeAvant,
        double volumeApres) {
}
