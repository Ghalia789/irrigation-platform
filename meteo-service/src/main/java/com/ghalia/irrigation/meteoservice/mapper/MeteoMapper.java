package com.ghalia.irrigation.meteoservice.mapper;

import org.springframework.stereotype.Component;

import com.ghalia.irrigation.meteoservice.dto.PrevisionResponse;
import com.ghalia.irrigation.meteoservice.dto.StationMeteoRequest;
import com.ghalia.irrigation.meteoservice.dto.StationMeteoResponse;
import com.ghalia.irrigation.meteoservice.model.Prevision;
import com.ghalia.irrigation.meteoservice.model.StationMeteo;

@Component
public class MeteoMapper {

    public StationMeteo toEntity(StationMeteoRequest request) {
        StationMeteo station = new StationMeteo();
        station.setNom(request.nom());
        station.setLatitude(request.latitude());
        station.setLongitude(request.longitude());
        station.setFournisseur(request.fournisseur());
        return station;
    }

    public StationMeteoResponse toResponse(StationMeteo station) {
        return new StationMeteoResponse(
            station.getId(),
            station.getNom(),
            station.getLatitude(),
            station.getLongitude(),
            station.getFournisseur()
        );
    }

    public PrevisionResponse toResponse(Prevision prevision) {
        return new PrevisionResponse(
            prevision.getId(),
            prevision.getDate(),
            prevision.getTemperatureMax(),
            prevision.getTemperatureMin(),
            prevision.getPluiePrevue(),
            prevision.getVent(),
            prevision.getStation().getId(),
            prevision.getStation().getNom()
        );
    }
}
