package com.ghalia.irrigation.meteoservice.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ghalia.irrigation.meteoservice.dto.PrevisionResponse;
import com.ghalia.irrigation.meteoservice.feign.OpenMeteoClient;
import com.ghalia.irrigation.meteoservice.mapper.MeteoMapper;
import com.ghalia.irrigation.meteoservice.model.Prevision;
import com.ghalia.irrigation.meteoservice.model.StationMeteo;
import com.ghalia.irrigation.meteoservice.repository.PrevisionRepository;
import com.ghalia.irrigation.meteoservice.repository.StationMeteoRepository;

@Service
public class PrevisionService {

    private static final String DAILY_PARAMS =
            "temperature_2m_max,temperature_2m_min,precipitation_sum,wind_speed_10m_max";

    @Autowired
    private StationMeteoRepository stationRepo;

    @Autowired
    private PrevisionRepository previsionRepo;

    @Autowired
    private OpenMeteoClient openMeteoClient;

    @Autowired
    private MeteoMapper mapper;

    @Transactional
    public List<PrevisionResponse> rafraichir(Long stationId) {
        StationMeteo station = stationRepo.findById(stationId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Station " + stationId + " introuvable"));

        var res = openMeteoClient.getForecast(
                station.getLatitude(),
                station.getLongitude(),
                DAILY_PARAMS,
                "auto",
                7);

        var d = res.daily();
        List<Prevision> previsions = new ArrayList<>();
        for (int i = 0; i < d.time().size(); i++) {
            LocalDate date = d.time().get(i);
            Prevision p = previsionRepo.findByStationIdAndDate(stationId, date)
                    .orElseGet(Prevision::new);
            p.setStation(station);
            p.setDate(date);
            p.setTemperatureMax(d.temperatureMax().get(i));
            p.setTemperatureMin(d.temperatureMin().get(i));
            p.setPluiePrevue(d.precipitation().get(i));
            p.setVent(d.wind().get(i));
            previsions.add(p);
        }

        return previsionRepo.saveAll(previsions).stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PrevisionResponse> lister(Long stationId, LocalDate from, LocalDate to) {
        if (!stationRepo.existsById(stationId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Station " + stationId + " introuvable");
        }
        List<Prevision> previsions;
        if (from != null && to != null) {
            previsions = previsionRepo.findByStationIdAndDateBetween(stationId, from, to);
        } else if (from != null) {
            previsions = previsionRepo.findByStationIdAndDateGreaterThanEqual(stationId, from);
        } else if (to != null) {
            previsions = previsionRepo.findByStationIdAndDateLessThanEqual(stationId, to);
        } else {
            previsions = previsionRepo.findByStationId(stationId);
        }
        return previsions.stream()
                .map(mapper::toResponse)
                .toList();
    }
}
