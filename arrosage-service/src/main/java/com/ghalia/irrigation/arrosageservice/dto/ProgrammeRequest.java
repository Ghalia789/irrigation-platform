package com.ghalia.irrigation.arrosageservice.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDateTime;

public record ProgrammeRequest(
        @NotNull Long parcelleId,
        @NotNull Long stationId,
        @NotNull LocalDateTime datePlanifiee,
        @Positive int duree,
        @Positive double volumePrevu) {
}
