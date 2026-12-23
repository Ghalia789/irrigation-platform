package com.ghalia.irrigation.arrosageservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ghalia.irrigation.arrosageservice.dto.MiseAJourMeteo;
import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteo;
import com.ghalia.irrigation.arrosageservice.mapper.ArrosageMapper;
import com.ghalia.irrigation.arrosageservice.model.DecisionArrosage;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.model.TypeDecision;
import com.ghalia.irrigation.arrosageservice.repository.DecisionArrosageRepository;
import com.ghalia.irrigation.arrosageservice.repository.JournalArrosageRepository;
import com.ghalia.irrigation.arrosageservice.repository.ProgrammeArrosageRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProgrammeArrosageMeteoServiceTest {
    @Mock
    private ProgrammeArrosageRepository programmeRepository;

    @Mock
    private JournalArrosageRepository journalRepository;

    @Mock
    private DecisionArrosageRepository decisionRepository;

    @Mock
    private ArrosageMapper mapper;

    @Mock
    private DecisionAjustementMeteo decisionAjustementMeteo;

    @InjectMocks
    private ProgrammeArrosageService service;

    @Test
    void applyingTheSameWeatherUpdateTwiceOnlyPostponesOnce() {
        long programmeId = 12L;
        String updateId = "forecast-update-2026-12-24-v1";
        LocalDateTime initialDate = LocalDate.of(2026, 12, 24).atTime(9, 0);
        ProgrammeArrosage programme = new ProgrammeArrosage();
        programme.setId(programmeId);
        programme.setDatePlanifiee(initialDate);
        programme.setVolumePrevu(100);
        programme.setVolumeOriginal(100.0);
        programme.setStatut(StatutProgramme.PLANIFIE);
        MiseAJourMeteo update = new MiseAJourMeteo(
                updateId,
                new PrevisionMeteo(initialDate.toLocalDate(), 5, 20, 0));
        DecisionAjustementMeteo.Resultat result = new DecisionAjustementMeteo.Resultat(
                TypeDecision.REPORT,
                "Pluie : report d'un jour.",
                initialDate.plusDays(1),
                100,
                StatutProgramme.REPORTE,
                false,
                false);
        Set<String> savedUpdates = new HashSet<>();

        when(programmeRepository.findById(programmeId)).thenReturn(Optional.of(programme));
        when(programmeRepository.save(any(ProgrammeArrosage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(decisionRepository.existsByProgrammeIdAndMiseAJourMeteoId(programmeId, updateId))
                .thenAnswer(invocation -> savedUpdates.contains(invocation.getArgument(1)));
        when(decisionRepository.save(any(DecisionArrosage.class))).thenAnswer(invocation -> {
            DecisionArrosage saved = invocation.getArgument(0);
            savedUpdates.add(saved.getMiseAJourMeteoId());
            return saved;
        });
        when(decisionAjustementMeteo.evaluer(programme, update.prevision())).thenReturn(result);

        assertTrue(service.appliquerMiseAJourMeteo(programmeId, update));
        assertFalse(service.appliquerMiseAJourMeteo(programmeId, update));
        assertEquals(initialDate.plusDays(1), programme.getDatePlanifiee());
        verify(programmeRepository, times(1)).save(programme);
        verify(decisionRepository, times(1)).save(any(DecisionArrosage.class));
        verify(decisionAjustementMeteo, times(1)).evaluer(programme, update.prevision());
    }
}
