package com.ghalia.irrigation.meteoservice.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ghalia.irrigation.meteoservice.dto.OpenMeteoResponse;
import com.ghalia.irrigation.meteoservice.feign.OpenMeteoClient;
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
    
    @Transactional
    public List<Prevision> rafraichir(Long stationId) {
        StationMeteo station = stationRepo.findById(stationId)
                .orElseThrow(() -> new NoSuchElementException("Station " + stationId + " introuvable"));

        OpenMeteoResponse res = openMeteoClient.getForecast(
                station.getLatitude(),
                station.getLongitude(),
                DAILY_PARAMS,
                "auto",
                7);

        var d = res.daily();
        List<Prevision> result = new ArrayList<>();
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
            result.add(p);
        }
        return previsionRepo.saveAll(result);
    }
    
    
}
