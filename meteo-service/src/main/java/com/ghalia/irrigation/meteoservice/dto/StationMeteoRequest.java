package com.ghalia.irrigation.meteoservice.dto;

import jakarta.validation.constraints.NotBlank;

public record StationMeteoRequest(
    @NotBlank String nom,
    double latitude,
    double longitude,
    String fournisseur
) {}
