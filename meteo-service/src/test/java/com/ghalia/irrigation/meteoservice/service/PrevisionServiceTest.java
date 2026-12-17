package com.ghalia.irrigation.meteoservice.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ghalia.irrigation.meteoservice.feign.OpenMeteoClient;
import com.ghalia.irrigation.meteoservice.mapper.MeteoMapper;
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

    @InjectMocks
    private PrevisionService service;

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

}
