package com.ghalia.irrigation.meteoservice.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ghalia.irrigation.meteoservice.repository.PrevisionRepository;
import com.ghalia.irrigation.meteoservice.repository.StationMeteoRepository;

@Service
public class PrevisionService {

    @Autowired
    private StationMeteoRepository stationRepo;

    @Autowired
    private PrevisionRepository previsionRepo;
    
    
}
