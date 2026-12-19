package com.ghalia.irrigation.arrosageservice.dto;

import java.time.LocalDateTime;

public record JournalResponse(
        Long id,
        Long programmeId,
        LocalDateTime dateExecution,
        double volumeReel,
        String remarque) {
}
