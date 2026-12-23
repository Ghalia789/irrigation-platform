package com.ghalia.irrigation.arrosageservice.service;

import com.ghalia.irrigation.arrosageservice.dto.DecisionResponse;
import com.ghalia.irrigation.arrosageservice.dto.JournalRequest;
import com.ghalia.irrigation.arrosageservice.dto.JournalResponse;
import com.ghalia.irrigation.arrosageservice.dto.MiseAJourMeteo;
import com.ghalia.irrigation.arrosageservice.dto.ProgrammeRequest;
import com.ghalia.irrigation.arrosageservice.dto.ProgrammeResponse;
import com.ghalia.irrigation.arrosageservice.mapper.ArrosageMapper;
import com.ghalia.irrigation.arrosageservice.model.DecisionArrosage;
import com.ghalia.irrigation.arrosageservice.model.JournalArrosage;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.repository.DecisionArrosageRepository;
import com.ghalia.irrigation.arrosageservice.repository.JournalArrosageRepository;
import com.ghalia.irrigation.arrosageservice.repository.ProgrammeArrosageRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProgrammeArrosageService {
    @Autowired
    private ProgrammeArrosageRepository programmeRepository;

    @Autowired
    private JournalArrosageRepository journalRepository;

    @Autowired
    private DecisionArrosageRepository decisionRepository;

    @Autowired
    private ArrosageMapper mapper;

    @Autowired
    private DecisionAjustementMeteo decisionAjustementMeteo;

    @Transactional
    public ProgrammeResponse creer(ProgrammeRequest request) {
        ProgrammeArrosage programme = new ProgrammeArrosage();
        programme.setParcelleId(request.parcelleId());
        programme.setStationId(request.stationId());
        programme.setDatePlanifiee(request.datePlanifiee());
        programme.setDuree(request.duree());
        programme.setVolumePrevu(request.volumePrevu());
        programme.setVolumeOriginal(request.volumePrevu());
        programme.setStatut(StatutProgramme.PLANIFIE);
        programme.setNonAjuste(false);
        return mapper.toResponse(programmeRepository.save(programme));
    }

    @Transactional
    public boolean appliquerMiseAJourMeteo(Long programmeId, MiseAJourMeteo miseAJour) {
        return appliquerMiseAJourMeteo(programmeId, miseAJour, null);
    }

    @Transactional
    public boolean appliquerMiseAJourMeteo(
            Long programmeId,
            MiseAJourMeteo miseAJour,
            String motifNonAjuste) {
        if (miseAJour == null || miseAJour.id() == null || miseAJour.id().isBlank()) {
            throw new IllegalArgumentException("L'identifiant de mise à jour météo est obligatoire");
        }

        ProgrammeArrosage programme = trouverProgramme(programmeId);
        if (decisionRepository.existsByProgrammeIdAndMiseAJourMeteoId(programmeId, miseAJour.id())) {
            return false;
        }

        if (programme.getStatut() == StatutProgramme.EXECUTE
                || programme.getStatut() == StatutProgramme.ANNULE) {
            return false;
        }

        // Existing rows may predate the original-volume field; capture their baseline before the first adjustment.
        if (programme.getVolumeOriginal() == null) {
            programme.setVolumeOriginal(programme.getVolumePrevu());
        }

        DecisionAjustementMeteo.Resultat resultat =
                decisionAjustementMeteo.evaluer(programme, miseAJour.prevision());
        if (resultat.ignore()) {
            return false;
        }

        double volumeAvant = programme.getVolumePrevu();
        programme.setDatePlanifiee(resultat.datePlanifiee());
        programme.setVolumePrevu(resultat.volumePrevu());
        programme.setStatut(resultat.statut());
        programme.setNonAjuste(resultat.nonAjuste());
        programmeRepository.save(programme);

        DecisionArrosage decision = new DecisionArrosage();
        decision.setProgramme(programme);
        decision.setDateDecision(LocalDateTime.now());
        decision.setType(resultat.type());
        decision.setMotif(motifNonAjuste == null ? resultat.motif() : motifNonAjuste);
        decision.setVolumeAvant(volumeAvant);
        decision.setVolumeApres(resultat.volumePrevu());
        decision.setMiseAJourMeteoId(miseAJour.id());
        decisionRepository.save(decision);
        return true;
    }

    @Transactional(readOnly = true)
    public List<ProgrammeResponse> lister() {
        return programmeRepository.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProgrammeResponse get(Long id) {
        return mapper.toResponse(trouverProgramme(id));
    }

    @Transactional(readOnly = true)
    public List<JournalResponse> journal(Long programmeId) {
        trouverProgramme(programmeId);
        return journalRepository.findByProgrammeId(programmeId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DecisionResponse> decisions(Long programmeId) {
        trouverProgramme(programmeId);
        return decisionRepository.findByProgrammeIdOrderByDateDecisionDesc(programmeId).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional
    public JournalResponse enregistrerExecution(Long programmeId, JournalRequest request) {
        ProgrammeArrosage programme = trouverProgramme(programmeId);
        programme.setStatut(StatutProgramme.EXECUTE);
        programmeRepository.save(programme);

        JournalArrosage journal = new JournalArrosage();
        journal.setProgramme(programme);
        journal.setDateExecution(request.dateExecution());
        journal.setVolumeReel(request.volumeReel());
        journal.setRemarque(request.remarque());
        return mapper.toResponse(journalRepository.save(journal));
    }

    private ProgrammeArrosage trouverProgramme(Long id) {
        return programmeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Programme " + id + " introuvable"));
    }
}
