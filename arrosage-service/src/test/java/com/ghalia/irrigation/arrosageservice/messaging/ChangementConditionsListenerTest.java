package com.ghalia.irrigation.arrosageservice.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ghalia.irrigation.arrosageservice.dto.ChangementConditionsEvent;
import com.ghalia.irrigation.arrosageservice.dto.MiseAJourMeteo;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.repository.ProgrammeArrosageRepository;
import com.ghalia.irrigation.arrosageservice.service.ProgrammeArrosageService;
import com.ghalia.irrigation.arrosageservice.service.WeatherUpdateId;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChangementConditionsListenerTest {
    private static final Long STATION_ID = 7L;
    private static final LocalDate DATE = LocalDate.of(2026, 12, 29);

    @Mock
    private ProgrammeArrosageRepository programmeRepository;

    @Mock
    private ProgrammeArrosageService programmeService;

    @InjectMocks
    private ChangementConditionsListener listener;

    private ProgrammeArrosage programme;

    @BeforeEach
    void setUp() {
        programme = new ProgrammeArrosage();
        programme.setId(42L);
        programme.setStationId(STATION_ID);
        programme.setDatePlanifiee(DATE.atTime(8, 30));
        programme.setStatut(StatutProgramme.PLANIFIE);
    }

    @Test
    void consumesEventAndDelegatesForecastToExistingAdjustmentService() {
        stubMatchingProgramme();

        listener.recevoir(event(1));

        ArgumentCaptor<MiseAJourMeteo> update = ArgumentCaptor.forClass(MiseAJourMeteo.class);
        verify(programmeService).appliquerMiseAJourMeteo(eq(programme.getId()), update.capture());
        assertEquals(DATE, update.getValue().prevision().date());
        assertEquals(2.5, update.getValue().prevision().pluieMm());
        assertEquals(34, update.getValue().prevision().temperatureMaxC());
        assertEquals(15, update.getValue().prevision().ventKmh());
        assertEquals(
                WeatherUpdateId.fromForecast(STATION_ID, DATE, 2.5, 34, 15),
                update.getValue().id());
    }

    @Test
    void repeatedEventUsesSameIdAndIsAppliedOnlyOnceByAdjustmentService() {
        stubMatchingProgramme();
        Set<String> appliedUpdateIds = new HashSet<>();
        when(programmeService.appliquerMiseAJourMeteo(
                eq(programme.getId()), any(MiseAJourMeteo.class)))
                .thenAnswer(invocation -> appliedUpdateIds.add(
                        ((MiseAJourMeteo) invocation.getArgument(1)).id()));

        listener.recevoir(event(1));
        listener.recevoir(event(1));

        ArgumentCaptor<MiseAJourMeteo> updates = ArgumentCaptor.forClass(MiseAJourMeteo.class);
        verify(programmeService, times(2))
                .appliquerMiseAJourMeteo(eq(programme.getId()), updates.capture());
        assertEquals(updates.getAllValues().get(0).id(), updates.getAllValues().get(1).id());
        assertEquals(1, appliedUpdateIds.size());
    }

    @Test
    void rejectsUnsupportedSchemaVersion() {
        assertThrows(IllegalArgumentException.class, () -> listener.recevoir(event(2)));

        verify(programmeRepository, never())
                .findByStationIdAndDatePlanifieeGreaterThanEqualAndDatePlanifieeLessThanAndStatutIn(
                        any(), any(), any(), any());
        verify(programmeService, never()).appliquerMiseAJourMeteo(any(), any());
    }

    private void stubMatchingProgramme() {
        when(programmeRepository
                .findByStationIdAndDatePlanifieeGreaterThanEqualAndDatePlanifieeLessThanAndStatutIn(
                        STATION_ID,
                        DATE.atStartOfDay(),
                        DATE.plusDays(1).atStartOfDay(),
                        List.of(StatutProgramme.PLANIFIE, StatutProgramme.REPORTE)))
                .thenReturn(List.of(programme));
    }

    private ChangementConditionsEvent event(int schemaVersion) {
        return new ChangementConditionsEvent(schemaVersion, STATION_ID, DATE, 2.5, 34, 15);
    }
}
