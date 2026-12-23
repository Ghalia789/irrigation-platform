package com.ghalia.irrigation.arrosageservice.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_decision_programme_meteo_update",
        columnNames = {"programme_id", "mise_a_jour_meteo_id"}))
public class DecisionArrosage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "programme_id", nullable = false)
    private ProgrammeArrosage programme;

    private LocalDateTime dateDecision;

    @Enumerated(EnumType.STRING)
    private TypeDecision type;

    private String motif;

    private double volumeAvant;

    private double volumeApres;

    @Column(name = "mise_a_jour_meteo_id")
    private String miseAJourMeteoId;
}
