package com.ghalia.irrigation.arrosageservice.service;

import com.ghalia.irrigation.arrosageservice.dto.DecisionResponse;
import com.ghalia.irrigation.arrosageservice.dto.JournalRequest;
import com.ghalia.irrigation.arrosageservice.dto.JournalResponse;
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

    @Transactional
    public ProgrammeResponse creer(ProgrammeRequest request) {
        ProgrammeArrosage programme = new ProgrammeArrosage();
        programme.setParcelleId(request.parcelleId());
        programme.setStationId(request.stationId());
        programme.setDatePlanifiee(request.datePlanifiee());
        programme.setDuree(request.duree());
        programme.setVolumePrevu(request.volumePrevu());
        programme.setStatut(StatutProgramme.PLANIFIE);
        programme.setNonAjuste(false);
        return mapper.toResponse(programmeRepository.save(programme));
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
