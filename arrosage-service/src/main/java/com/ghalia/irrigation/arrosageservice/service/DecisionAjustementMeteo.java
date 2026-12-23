package com.ghalia.irrigation.arrosageservice.service;

import com.ghalia.irrigation.arrosageservice.config.AjustementMeteoProperties;
import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteo;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.model.TypeDecision;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Priorité stricte : programme terminal, prévision disponible, pluie (annulation avant report),
 * chaleur et vent, puis restauration du volume initial.
 */
@Component
public class DecisionAjustementMeteo {
    private final AjustementMeteoProperties properties;

    @Autowired
    public DecisionAjustementMeteo(AjustementMeteoProperties properties) {
        this.properties = properties;
    }

    public Resultat evaluer(ProgrammeArrosage programme, PrevisionMeteo prevision) {
        LocalDateTime datePlanifiee = programme.getDatePlanifiee();
        double volumeActuel = programme.getVolumePrevu();
        double volumeOriginal = programme.getVolumeOriginal() == null
                ? volumeActuel
                : programme.getVolumeOriginal();

        if (programme.getStatut() == StatutProgramme.EXECUTE
                || programme.getStatut() == StatutProgramme.ANNULE) {
            return new Resultat(
                    TypeDecision.AUCUN_CHANGEMENT,
                    "Programme exécuté ou annulé : mise à jour ignorée.",
                    datePlanifiee,
                    volumeActuel,
                    programme.getStatut(),
                    programme.isNonAjuste(),
                    true);
        }

        if (prevision == null || prevision.date() == null
                || !prevision.date().equals(datePlanifiee.toLocalDate())) {
            return new Resultat(
                    TypeDecision.NON_AJUSTE,
                    "Aucune prévision disponible pour la date planifiée ; programme conservé.",
                    datePlanifiee,
                    volumeActuel,
                    programme.getStatut(),
                    true,
                    false);
        }

        if (prevision.pluieMm() >= properties.getPluieAnnulationMm()) {
            return new Resultat(
                    TypeDecision.ANNULATION,
                    "Programme annulé : pluie prévue de " + prevision.pluieMm()
                            + " mm (seuil " + properties.getPluieAnnulationMm() + " mm).",
                    datePlanifiee,
                    volumeActuel,
                    StatutProgramme.ANNULE,
                    false,
                    false);
        }

        if (prevision.pluieMm() >= properties.getPluieReportMm()) {
            return new Resultat(
                    TypeDecision.REPORT,
                    "Programme reporté d'un jour : pluie prévue de " + prevision.pluieMm() + " mm.",
                    datePlanifiee.plusDays(1),
                    volumeActuel,
                    StatutProgramme.REPORTE,
                    false,
                    false);
        }

        double augmentationPourcent = 0;
        StringBuilder motif = new StringBuilder();
        if (prevision.temperatureMaxC() >= properties.getTemperatureMaxC()) {
            augmentationPourcent += properties.getAugmentationChaleurPourcent();
            motif.append("chaleur (").append(prevision.temperatureMaxC()).append(" °C)");
        }
        if (prevision.ventKmh() >= properties.getVentKmh()) {
            augmentationPourcent += properties.getAugmentationVentPourcent();
            if (!motif.isEmpty()) {
                motif.append(" et ");
            }
            motif.append("vent (").append(prevision.ventKmh()).append(" km/h)");
        }

        if (augmentationPourcent > 0) {
            double volumeApres = volumeOriginal * (1 + augmentationPourcent / 100);
            return new Resultat(
                    TypeDecision.AUGMENTATION,
                    "Volume augmenté de " + augmentationPourcent + " % à cause de " + motif + ".",
                    datePlanifiee,
                    volumeApres,
                    programme.getStatut(),
                    false,
                    false);
        }

        boolean volumeRestaure = Double.compare(volumeActuel, volumeOriginal) != 0;
        return new Resultat(
                volumeRestaure ? TypeDecision.RESTAURATION : TypeDecision.AUCUN_CHANGEMENT,
                volumeRestaure
                        ? "Aucun seuil météo atteint ; volume initial restauré."
                        : "Aucun seuil météo atteint ; programme inchangé.",
                datePlanifiee,
                volumeOriginal,
                programme.getStatut(),
                false,
                false);
    }

    public record Resultat(
            TypeDecision type,
            String motif,
            LocalDateTime datePlanifiee,
            double volumePrevu,
            StatutProgramme statut,
            boolean nonAjuste,
            boolean ignore) {
    }
}
