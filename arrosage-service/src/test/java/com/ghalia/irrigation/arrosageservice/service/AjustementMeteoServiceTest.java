package com.ghalia.irrigation.arrosageservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ghalia.irrigation.arrosageservice.dto.DecisionResponse;
import com.ghalia.irrigation.arrosageservice.dto.MiseAJourMeteo;
import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteoResponse;
import com.ghalia.irrigation.arrosageservice.mapper.ArrosageMapper;
import com.ghalia.irrigation.arrosageservice.model.DecisionArrosage;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.model.TypeDecision;
import com.ghalia.irrigation.arrosageservice.repository.DecisionArrosageRepository;
import com.ghalia.irrigation.arrosageservice.repository.ProgrammeArrosageRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AjustementMeteoServiceTest {
    private static final Long PROGRAMME_ID = 4L;
    private static final Long STATION_ID = 9L;

    @Mock
    private ProgrammeArrosageRepository programmeRepository;

    @Mock
    private DecisionArrosageRepository decisionRepository;

    @Mock
    private ProgrammeArrosageService programmeService;

    @Mock
    private MeteoForecastClient meteoForecastClient;

    @Mock
    private ArrosageMapper mapper;

    @InjectMocks
    private AjustementMeteoService service;

    private final Map<String, DecisionArrosage> decisions = new HashMap<>();
    private ProgrammeArrosage programme;
    private LocalDate plannedDate;

    @BeforeEach
    void setUp() {
        plannedDate = LocalDate.of(2026, 12, 24);
        programme = new ProgrammeArrosage();
        programme.setId(PROGRAMME_ID);
        programme.setStationId(STATION_ID);
        programme.setDatePlanifiee(plannedDate.atTime(9, 0));
        programme.setVolumeOriginal(100.0);
        programme.setVolumePrevu(100);
        programme.setStatut(StatutProgramme.PLANIFIE);

        when(programmeRepository.findById(PROGRAMME_ID)).thenReturn(Optional.of(programme));
        when(decisionRepository.findByProgrammeIdAndMiseAJourMeteoId(eq(PROGRAMME_ID), anyString()))
                .thenAnswer(invocation -> Optional.ofNullable(
                        decisions.get(invocation.getArgument(1))));
        when(mapper.toResponse(any(DecisionArrosage.class))).thenAnswer(invocation -> {
            DecisionArrosage decision = invocation.getArgument(0);
            return new DecisionResponse(
                    decision.getId(),
                    decision.getProgramme().getId(),
                    decision.getDateDecision(),
                    decision.getType(),
                    decision.getMotif(),
                    decision.getVolumeAvant(),
                    decision.getVolumeApres());
        });
    }

    @Test
    void appliesAndReturnsDecisionForTheMatchingForecast() {
        PrevisionMeteoResponse forecast = forecast(plannedDate, 0, 35, 18, 12);
        when(meteoForecastClient.previsions(STATION_ID, plannedDate))
                .thenReturn(MeteoForecastClient.FetchResult.success(List.of(forecast)));
        stubApplication(TypeDecision.AUGMENTATION);

        Optional<DecisionResponse> result = service.ajuster(PROGRAMME_ID);

        assertTrue(result.isPresent());
        assertEquals(TypeDecision.AUGMENTATION, result.get().type());
        ArgumentCaptor<MiseAJourMeteo> update = ArgumentCaptor.forClass(MiseAJourMeteo.class);
        verify(programmeService).appliquerMiseAJourMeteo(eq(PROGRAMME_ID), update.capture());
        assertEquals(plannedDate, update.getValue().prevision().date());
        assertEquals(35, update.getValue().prevision().temperatureMaxC());
        assertEquals(0, update.getValue().prevision().pluieMm());
        assertNotNull(update.getValue().id());
    }

    @Test
    void appliesMissingForecastRuleWhenResponseIsEmpty() {
        when(meteoForecastClient.previsions(STATION_ID, plannedDate))
                .thenReturn(MeteoForecastClient.FetchResult.success(List.of()));
        stubApplication(TypeDecision.NON_AJUSTE);

        Optional<DecisionResponse> result = service.ajuster(PROGRAMME_ID);

        assertTrue(result.isPresent());
        assertEquals(TypeDecision.NON_AJUSTE, result.get().type());
        ArgumentCaptor<MiseAJourMeteo> update = ArgumentCaptor.forClass(MiseAJourMeteo.class);
        verify(programmeService).appliquerMiseAJourMeteo(eq(PROGRAMME_ID), update.capture());
        assertNull(update.getValue().prevision());
    }

    @Test
    void recordsUnavailableReasonAndKeepsProgrammeNonAdjusted() {
        String reason = "Météo indisponible : connexion refusée";
        when(meteoForecastClient.previsions(STATION_ID, plannedDate))
                .thenReturn(MeteoForecastClient.FetchResult.unavailable(reason));
        stubFailureApplication();

        Optional<DecisionResponse> result = service.ajuster(PROGRAMME_ID);

        assertTrue(result.isPresent());
        assertEquals(TypeDecision.NON_AJUSTE, result.get().type());
        assertEquals(reason, result.get().motif());
        verify(programmeService).appliquerMiseAJourMeteo(
                eq(PROGRAMME_ID), any(MiseAJourMeteo.class), eq(reason));
    }

    @Test
    void successfulForecastCanAdjustAfterAnUnavailableCall() {
        String reason = "Météo indisponible : délai dépassé";
        when(meteoForecastClient.previsions(STATION_ID, plannedDate))
                .thenReturn(MeteoForecastClient.FetchResult.unavailable(reason))
                .thenReturn(MeteoForecastClient.FetchResult.success(
                        List.of(forecast(plannedDate, 0, 35, 18, 12))));
        stubFailureApplication();
        stubApplication(TypeDecision.AUGMENTATION);

        DecisionResponse failedCall = service.ajuster(PROGRAMME_ID).orElseThrow();
        DecisionResponse recoveredCall = service.ajuster(PROGRAMME_ID).orElseThrow();

        assertEquals(TypeDecision.NON_AJUSTE, failedCall.type());
        assertEquals(TypeDecision.AUGMENTATION, recoveredCall.type());
        assertNotEquals(failedCall.motif(), recoveredCall.motif());
        verify(programmeService).appliquerMiseAJourMeteo(
                eq(PROGRAMME_ID), any(MiseAJourMeteo.class), eq(reason));
        verify(programmeService).appliquerMiseAJourMeteo(
                eq(PROGRAMME_ID), any(MiseAJourMeteo.class));
    }

    @Test
    void repeatedUnchangedForecastUsesTheSameUpdateId() {
        when(meteoForecastClient.previsions(STATION_ID, plannedDate))
                .thenReturn(MeteoForecastClient.FetchResult.success(
                        List.of(forecast(plannedDate, 0, 35, 18, 12))));
        stubApplication(TypeDecision.AUGMENTATION);

        service.ajuster(PROGRAMME_ID);
        service.ajuster(PROGRAMME_ID);

        ArgumentCaptor<MiseAJourMeteo> updates = ArgumentCaptor.forClass(MiseAJourMeteo.class);
        verify(programmeService, times(2))
                .appliquerMiseAJourMeteo(eq(PROGRAMME_ID), updates.capture());
        assertEquals(updates.getAllValues().get(0).id(), updates.getAllValues().get(1).id());
        assertEquals(1, decisions.size());
    }

    @Test
    void staleForecastAfterPostponementDoesNotPostponeProgrammeAgain() {
        PrevisionMeteoResponse originalForecast = forecast(plannedDate, 5, 25, 16, 10);
        when(meteoForecastClient.previsions(STATION_ID, plannedDate))
                .thenReturn(MeteoForecastClient.FetchResult.success(List.of(originalForecast)));
        when(meteoForecastClient.previsions(STATION_ID, plannedDate.plusDays(1)))
                .thenReturn(MeteoForecastClient.FetchResult.success(List.of(originalForecast)));
        stubPostponementAndMissingForecast();

        DecisionResponse firstCall = service.ajuster(PROGRAMME_ID).orElseThrow();
        DecisionResponse secondCall = service.ajuster(PROGRAMME_ID).orElseThrow();

        assertEquals(TypeDecision.REPORT, firstCall.type());
        assertEquals(TypeDecision.NON_AJUSTE, secondCall.type());
        assertEquals(plannedDate.plusDays(1).atTime(9, 0), programme.getDatePlanifiee());
        verify(meteoForecastClient).previsions(STATION_ID, plannedDate.plusDays(1));
        verify(programmeService, times(2))
                .appliquerMiseAJourMeteo(eq(PROGRAMME_ID), any(MiseAJourMeteo.class));
    }

    private void stubApplication(TypeDecision type) {
        when(programmeService.appliquerMiseAJourMeteo(
                eq(PROGRAMME_ID), any(MiseAJourMeteo.class)))
                .thenAnswer(invocation -> recordDecision(
                        invocation.getArgument(1), type, "Décision météo appliquée."));
    }

    private void stubFailureApplication() {
        when(programmeService.appliquerMiseAJourMeteo(
                eq(PROGRAMME_ID), any(MiseAJourMeteo.class), nullable(String.class)))
                .thenAnswer(invocation -> recordDecision(
                        invocation.getArgument(1),
                        TypeDecision.NON_AJUSTE,
                        invocation.getArgument(2)));
    }

    private void stubPostponementAndMissingForecast() {
        when(programmeService.appliquerMiseAJourMeteo(
                eq(PROGRAMME_ID), any(MiseAJourMeteo.class)))
                .thenAnswer(invocation -> {
                    MiseAJourMeteo update = invocation.getArgument(1);
                    TypeDecision type = update.prevision() == null
                            ? TypeDecision.NON_AJUSTE
                            : TypeDecision.REPORT;
                    boolean saved = recordDecision(update, type, "Décision météo appliquée.");
                    if (type == TypeDecision.REPORT) {
                        programme.setDatePlanifiee(programme.getDatePlanifiee().plusDays(1));
                        programme.setStatut(StatutProgramme.REPORTE);
                    }
                    return saved;
                });
    }

    private boolean recordDecision(MiseAJourMeteo update, TypeDecision type, String motif) {
        if (decisions.containsKey(update.id())) {
            return false;
        }
        DecisionArrosage decision = new DecisionArrosage();
        decision.setId((long) decisions.size() + 1);
        decision.setProgramme(programme);
        decision.setDateDecision(LocalDateTime.now());
        decision.setType(type);
        decision.setMotif(motif);
        decision.setVolumeAvant(programme.getVolumePrevu());
        decision.setVolumeApres(programme.getVolumePrevu());
        decisions.put(update.id(), decision);
        return true;
    }

    private PrevisionMeteoResponse forecast(
            LocalDate date,
            double rain,
            double maxTemperature,
            double minTemperature,
            double wind) {
        return new PrevisionMeteoResponse(
                1L, date, maxTemperature, minTemperature, rain, wind, STATION_ID, "Station");
    }
}
