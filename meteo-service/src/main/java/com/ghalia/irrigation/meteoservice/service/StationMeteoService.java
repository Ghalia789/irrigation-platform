package com.ghalia.irrigation.meteoservice.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.ghalia.irrigation.meteoservice.dto.StationMeteoRequest;
import com.ghalia.irrigation.meteoservice.dto.StationMeteoResponse;
import com.ghalia.irrigation.meteoservice.mapper.MeteoMapper;
import com.ghalia.irrigation.meteoservice.repository.StationMeteoRepository;

@Service
public class StationMeteoService {

    @Autowired
    private StationMeteoRepository stationRepo;

    @Autowired
    private MeteoMapper mapper;

    @Transactional
    public StationMeteoResponse creer(StationMeteoRequest request) {
        return mapper.toResponse(stationRepo.save(mapper.toEntity(request)));
    }

    @Transactional(readOnly = true)
    public List<StationMeteoResponse> lister() {
        return stationRepo.findAll().stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StationMeteoResponse get(Long id) {
        return mapper.toResponse(stationRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Station " + id + " introuvable")));
    }

    @Transactional
    public StationMeteoResponse modifier(Long id, StationMeteoRequest request) {
        return stationRepo.findById(id).map(station -> {
            station.setNom(request.nom());
            station.setLatitude(request.latitude());
            station.setLongitude(request.longitude());
            station.setFournisseur(request.fournisseur());
            return mapper.toResponse(stationRepo.save(station));
        }).orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "Station " + id + " introuvable"));
    }

    @Transactional
    public void supprimer(Long id) {
        if (!stationRepo.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Station " + id + " introuvable");
        }
        stationRepo.deleteById(id);
    }
}
