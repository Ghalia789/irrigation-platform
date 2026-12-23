package com.ghalia.irrigation.arrosageservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.time.LocalDateTime;

public record JournalRequest(
        @NotNull LocalDateTime dateExecution,
        @PositiveOrZero double volumeReel,
        String remarque) {
}
