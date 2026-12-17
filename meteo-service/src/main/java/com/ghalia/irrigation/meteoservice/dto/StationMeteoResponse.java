package com.ghalia.irrigation.meteoservice.dto;

public record StationMeteoResponse(
    Long id,
    String nom,
    double latitude,
    double longitude,
    String fournisseur
) {}
