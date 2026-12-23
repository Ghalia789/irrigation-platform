package com.ghalia.irrigation.arrosageservice.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties(prefix = "arrosage.ajustement-meteo")
public class AjustementMeteoProperties {
    @NotNull
    @PositiveOrZero
    private Double pluieAnnulationMm;

    @NotNull
    @PositiveOrZero
    private Double pluieReportMm;

    @NotNull
    private Double temperatureMaxC;

    @NotNull
    @PositiveOrZero
    private Double ventKmh;

    @NotNull
    @PositiveOrZero
    private Double augmentationChaleurPourcent;

    @NotNull
    @PositiveOrZero
    private Double augmentationVentPourcent;
}
