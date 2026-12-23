package com.ghalia.irrigation.arrosageservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ghalia.irrigation.arrosageservice.config.AjustementMeteoProperties;
import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteo;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.model.TypeDecision;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DecisionAjustementMeteoTest {
    private DecisionAjustementMeteo decision;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        AjustementMeteoProperties properties = new AjustementMeteoProperties();
        properties.setPluieAnnulationMm(10.0);
        properties.setPluieReportMm(3.0);
        properties.setTemperatureMaxC(32.0);
        properties.setVentKmh(30.0);
        properties.setAugmentationChaleurPourcent(20.0);
        properties.setAugmentationVentPourcent(10.0);
        decision = new DecisionAjustementMeteo(properties);
        date = LocalDate.of(2026, 12, 24);
    }

    @Test
    void cancelsWhenRainReachesCancellationThreshold() {
        DecisionAjustementMeteo.Resultat result = decision.evaluer(programme(100, 100), prevision(10, 20, 10));

        assertEquals(TypeDecision.ANNULATION, result.type());
        assertEquals(StatutProgramme.ANNULE, result.statut());
        assertTrue(result.motif().contains("10.0 mm"));
    }

    @Test
    void postponesWhenRainReachesPostponementThreshold() {
        ProgrammeArrosage programme = programme(100, 100);
        DecisionAjustementMeteo.Resultat result = decision.evaluer(programme, prevision(3, 32, 30));

        assertEquals(TypeDecision.REPORT, result.type());
        assertEquals(date.plusDays(1).atTime(9, 0), result.datePlanifiee());
        assertEquals(100, result.volumePrevu());
    }

    @Test
    void increasesVolumeForHeat() {
        DecisionAjustementMeteo.Resultat result = decision.evaluer(programme(100, 100), prevision(0, 32, 0));

        assertEquals(TypeDecision.AUGMENTATION, result.type());
        assertEquals(120, result.volumePrevu(), 0.000001);
    }

    @Test
    void increasesVolumeForWind() {
        DecisionAjustementMeteo.Resultat result = decision.evaluer(programme(100, 100), prevision(0, 20, 30));

        assertEquals(TypeDecision.AUGMENTATION, result.type());
        assertEquals(110, result.volumePrevu(), 0.000001);
    }

    @Test
    void addsHeatAndWindIncreasesTogether() {
        DecisionAjustementMeteo.Resultat result = decision.evaluer(programme(100, 100), prevision(0, 32, 30));

        assertEquals(TypeDecision.AUGMENTATION, result.type());
        assertEquals(130, result.volumePrevu(), 0.000001);
        assertTrue(result.motif().contains("chaleur"));
        assertTrue(result.motif().contains("vent"));
    }

    @Test
    void leavesVolumeUnchangedWhenNoThresholdIsMet() {
        DecisionAjustementMeteo.Resultat result = decision.evaluer(programme(100, 100), prevision(2.9, 31.9, 29.9));

        assertEquals(TypeDecision.AUCUN_CHANGEMENT, result.type());
        assertEquals(100, result.volumePrevu());
    }

    @Test
    void restoresVolumeFromOriginalBaselineWhenNoThresholdIsMet() {
        DecisionAjustementMeteo.Resultat result = decision.evaluer(programme(135, 100), prevision(0, 20, 0));

        assertEquals(TypeDecision.RESTAURATION, result.type());
        assertEquals(100, result.volumePrevu());
    }

    @Test
    void marksProgrammeNotAdjustedWhenForecastIsMissingOrForAnotherDate() {
        ProgrammeArrosage programme = programme(100, 100);

        DecisionAjustementMeteo.Resultat missing = decision.evaluer(programme, null);
        DecisionAjustementMeteo.Resultat wrongDate = decision.evaluer(
                programme,
                new PrevisionMeteo(date.plusDays(1), 0, 20, 0));

        assertEquals(TypeDecision.NON_AJUSTE, missing.type());
        assertTrue(missing.nonAjuste());
        assertEquals(100, missing.volumePrevu());
        assertEquals(programme.getDatePlanifiee(), missing.datePlanifiee());
        assertEquals(programme.getStatut(), missing.statut());
        assertEquals(TypeDecision.NON_AJUSTE, wrongDate.type());
    }

    @Test
    void appliesAllThresholdsAtTheirExactValuesAndGivesRainPriority() {
        assertEquals(
                TypeDecision.ANNULATION,
                decision.evaluer(programme(100, 100), prevision(10, 32, 30)).type());
        assertEquals(
                TypeDecision.REPORT,
                decision.evaluer(programme(100, 100), prevision(3, 32, 30)).type());
        DecisionAjustementMeteo.Resultat chaleur = decision.evaluer(
            programme(100, 100), prevision(0, 32, 0));
        DecisionAjustementMeteo.Resultat vent = decision.evaluer(
            programme(100, 100), prevision(0, 20, 30));

        assertEquals(120.0, chaleur.volumePrevu(), 0.000001);
        assertEquals(110.0, vent.volumePrevu(), 0.000001);
    }

    @Test
    void ignoresExecutedAndCancelledProgrammes() {
        ProgrammeArrosage executed = programme(100, 100);
        executed.setStatut(StatutProgramme.EXECUTE);
        ProgrammeArrosage cancelled = programme(100, 100);
        cancelled.setStatut(StatutProgramme.ANNULE);

        assertTrue(decision.evaluer(executed, prevision(10, 40, 40)).ignore());
        assertTrue(decision.evaluer(cancelled, prevision(10, 40, 40)).ignore());
        assertFalse(decision.evaluer(programme(100, 100), prevision(0, 20, 0)).ignore());
    }

    private ProgrammeArrosage programme(double volumePrevu, double volumeOriginal) {
        ProgrammeArrosage programme = new ProgrammeArrosage();
        programme.setDatePlanifiee(date.atTime(9, 0));
        programme.setVolumePrevu(volumePrevu);
        programme.setVolumeOriginal(volumeOriginal);
        programme.setStatut(StatutProgramme.PLANIFIE);
        return programme;
    }

    private PrevisionMeteo prevision(double pluie, double temperatureMax, double vent) {
        return new PrevisionMeteo(date, pluie, temperatureMax, vent);
    }
}
