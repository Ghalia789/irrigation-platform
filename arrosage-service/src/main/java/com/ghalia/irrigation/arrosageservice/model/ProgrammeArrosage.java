package com.ghalia.irrigation.arrosageservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProgrammeArrosage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long parcelleId;

    private Long stationId;

    private LocalDateTime datePlanifiee;

    private int duree;

    private double volumePrevu;

    private Double volumeOriginal;

    @Enumerated(EnumType.STRING)
    private StatutProgramme statut;

    private boolean nonAjuste;
}
