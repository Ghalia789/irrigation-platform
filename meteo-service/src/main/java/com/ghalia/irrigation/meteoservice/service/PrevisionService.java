package com.ghalia.irrigation.meteoservice.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ghalia.irrigation.meteoservice.dto.PrevisionResponse;
import com.ghalia.irrigation.meteoservice.event.ChangementConditionsEvent;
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

    @Autowired
    private ApplicationEventPublisher eventPublisher;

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
            Optional<Prevision> existing = previsionRepo.findByStationIdAndDate(stationId, date);
            Prevision p = existing.orElseGet(Prevision::new);
            boolean changed = existing.isEmpty()
                    || Double.compare(p.getTemperatureMax(), d.temperatureMax().get(i)) != 0
                    || Double.compare(p.getTemperatureMin(), d.temperatureMin().get(i)) != 0
                    || Double.compare(p.getPluiePrevue(), d.precipitation().get(i)) != 0
                    || Double.compare(p.getVent(), d.wind().get(i)) != 0;
            p.setStation(station);
            p.setDate(date);
            p.setTemperatureMax(d.temperatureMax().get(i));
            p.setTemperatureMin(d.temperatureMin().get(i));
            p.setPluiePrevue(d.precipitation().get(i));
            p.setVent(d.wind().get(i));
            previsions.add(p);
            if (changed) {
                eventPublisher.publishEvent(new ChangementConditionsEvent(
                        1,
                        stationId,
                        date,
                        d.precipitation().get(i),
                        d.temperatureMax().get(i),
                        d.wind().get(i)));
            }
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
