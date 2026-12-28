package com.ghalia.irrigation.meteoservice.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.ghalia.irrigation.meteoservice.dto.OpenMeteoResponse;
import com.ghalia.irrigation.meteoservice.dto.PrevisionResponse;
import com.ghalia.irrigation.meteoservice.event.ChangementConditionsEvent;
import com.ghalia.irrigation.meteoservice.feign.OpenMeteoClient;
import com.ghalia.irrigation.meteoservice.mapper.MeteoMapper;
import com.ghalia.irrigation.meteoservice.model.Prevision;
import com.ghalia.irrigation.meteoservice.model.StationMeteo;
import com.ghalia.irrigation.meteoservice.repository.PrevisionRepository;
import com.ghalia.irrigation.meteoservice.repository.StationMeteoRepository;

@ExtendWith(MockitoExtension.class)
class PrevisionServiceTest {

    @Mock
    private StationMeteoRepository stationRepo;

    @Mock
    private PrevisionRepository previsionRepo;

    @Mock
    private OpenMeteoClient openMeteoClient;

    @Mock
    private MeteoMapper mapper;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private PrevisionService service;

    private StationMeteo station;
    private LocalDate forecastDate;

    @BeforeEach
    void setUp() {
        station = new StationMeteo(7L, "Monastir", 35.7, 10.8, "Open-Meteo");
        forecastDate = LocalDate.of(2026, 12, 29);
    }

    @Test
    void listerFiltersByFromWhenOnlyFromIsProvided() {
        Long stationId = 1L;
        LocalDate from = LocalDate.of(2026, 12, 1);
        when(stationRepo.existsById(stationId)).thenReturn(true);
        when(previsionRepo.findByStationIdAndDateGreaterThanEqual(stationId, from)).thenReturn(List.of());

        assertTrue(service.lister(stationId, from, null).isEmpty());

        verify(previsionRepo).findByStationIdAndDateGreaterThanEqual(stationId, from);
    }

    @Test
    void listerFiltersByToWhenOnlyToIsProvided() {
        Long stationId = 1L;
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(stationRepo.existsById(stationId)).thenReturn(true);
        when(previsionRepo.findByStationIdAndDateLessThanEqual(stationId, to)).thenReturn(List.of());

        assertTrue(service.lister(stationId, null, to).isEmpty());

        verify(previsionRepo).findByStationIdAndDateLessThanEqual(stationId, to);
    }

    @Test
    void publishesEventForNewForecast() {
        stubForecast(2, 34, 20, 15);
        when(previsionRepo.findByStationIdAndDate(station.getId(), forecastDate))
                .thenReturn(Optional.empty());

        service.rafraichir(station.getId());

        ArgumentCaptor<ChangementConditionsEvent> event =
                ArgumentCaptor.forClass(ChangementConditionsEvent.class);
        verify(eventPublisher).publishEvent(event.capture());
        assertEquals(1, event.getValue().schemaVersion());
        assertEquals(station.getId(), event.getValue().stationId());
        assertEquals(forecastDate, event.getValue().forecastDate());
        assertEquals(2, event.getValue().rainMm());
        assertEquals(34, event.getValue().temperatureMaxC());
        assertEquals(15, event.getValue().windKmh());
    }

    @Test
    void publishesEventWhenExistingForecastValuesChange() {
        Prevision existing = existingForecast(1, 34, 20, 15);
        stubForecast(2, 34, 20, 15);
        when(previsionRepo.findByStationIdAndDate(station.getId(), forecastDate))
                .thenReturn(Optional.of(existing));

        service.rafraichir(station.getId());

        verify(eventPublisher).publishEvent(any(ChangementConditionsEvent.class));
    }

    @Test
    void doesNotPublishEventWhenForecastValuesAreUnchanged() {
        Prevision existing = existingForecast(2, 34, 20, 15);
        stubForecast(2, 34, 20, 15);
        when(previsionRepo.findByStationIdAndDate(station.getId(), forecastDate))
                .thenReturn(Optional.of(existing));

        service.rafraichir(station.getId());

        verify(eventPublisher, never()).publishEvent(any(ChangementConditionsEvent.class));
    }

    private void stubForecast(double rain, double maxTemperature, double minTemperature, double wind) {
        when(stationRepo.findById(station.getId())).thenReturn(Optional.of(station));
        when(openMeteoClient.getForecast(
                anyDouble(), anyDouble(), anyString(), anyString(), anyInt()))
                .thenReturn(new OpenMeteoResponse(new OpenMeteoResponse.Daily(
                        List.of(forecastDate),
                        List.of(maxTemperature),
                        List.of(minTemperature),
                        List.of(rain),
                        List.of(wind))));
        when(previsionRepo.saveAll(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponse(any(Prevision.class))).thenReturn(
                new PrevisionResponse(null, forecastDate, maxTemperature, minTemperature, rain, wind,
                        station.getId(), station.getNom()));
    }

    private Prevision existingForecast(
            double rain, double maxTemperature, double minTemperature, double wind) {
        Prevision existing = new Prevision();
        existing.setStation(station);
        existing.setDate(forecastDate);
        existing.setPluiePrevue(rain);
        existing.setTemperatureMax(maxTemperature);
        existing.setTemperatureMin(minTemperature);
        existing.setVent(wind);
        return existing;
    }
}
