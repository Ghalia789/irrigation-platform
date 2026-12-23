package com.ghalia.irrigation.arrosageservice.service;

import com.ghalia.irrigation.arrosageservice.dto.DecisionResponse;
import com.ghalia.irrigation.arrosageservice.dto.MiseAJourMeteo;
import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteo;
import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteoResponse;
import com.ghalia.irrigation.arrosageservice.mapper.ArrosageMapper;
import com.ghalia.irrigation.arrosageservice.model.DecisionArrosage;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.repository.DecisionArrosageRepository;
import com.ghalia.irrigation.arrosageservice.repository.ProgrammeArrosageRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AjustementMeteoService {
    @Autowired
    private ProgrammeArrosageRepository programmeRepository;

    @Autowired
    private DecisionArrosageRepository decisionRepository;

    @Autowired
    private ProgrammeArrosageService programmeService;

    @Autowired
    private MeteoForecastClient meteoForecastClient;

    @Autowired
    private ArrosageMapper mapper;

    public Optional<DecisionResponse> ajuster(Long programmeId) {
        ProgrammeArrosage programme = programmeRepository.findById(programmeId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Programme " + programmeId + " introuvable"));

        if (programme.getStatut() == StatutProgramme.EXECUTE
                || programme.getStatut() == StatutProgramme.ANNULE) {
            return Optional.empty();
        }
        if (programme.getStationId() == null || programme.getDatePlanifiee() == null) {
            throw new IllegalStateException("Le programme doit avoir une station et une date planifiée");
        }

        LocalDate date = programme.getDatePlanifiee().toLocalDate();
        MeteoForecastClient.FetchResult result =
                meteoForecastClient.previsions(programme.getStationId(), date);

        if (result.indisponible()) {
            String updateId = updateId(programme.getStationId(), date, "service-indisponible");
            MiseAJourMeteo update = new MiseAJourMeteo(updateId, null);
            programmeService.appliquerMiseAJourMeteo(programmeId, update, result.erreur());
            return findDecision(programmeId, updateId);
        }

        Optional<PrevisionMeteoResponse> matchingForecast = result.previsions() == null
                ? Optional.empty()
                : result.previsions().stream()
                        .filter(prevision -> date.equals(prevision.date()))
                        .findFirst();

        if (matchingForecast.isEmpty()) {
            String updateId = updateId(programme.getStationId(), date, "prevision-absente");
            programmeService.appliquerMiseAJourMeteo(
                    programmeId,
                    new MiseAJourMeteo(updateId, null));
            return findDecision(programmeId, updateId);
        }

        PrevisionMeteoResponse forecast = matchingForecast.get();
        String updateId = updateId(programme.getStationId(), forecast);
        PrevisionMeteo prevision = new PrevisionMeteo(
                forecast.date(),
                forecast.pluiePrevue(),
                forecast.temperatureMax(),
                forecast.vent());
        programmeService.appliquerMiseAJourMeteo(
                programmeId,
                new MiseAJourMeteo(updateId, prevision));
        return findDecision(programmeId, updateId);
    }

    private Optional<DecisionResponse> findDecision(Long programmeId, String updateId) {
        return decisionRepository.findByProgrammeIdAndMiseAJourMeteoId(programmeId, updateId)
                .map(mapper::toResponse);
    }

    private String updateId(Long stationId, PrevisionMeteoResponse prevision) {
        // Including the forecast date makes the next planned day's forecast a distinct update.
        String values = String.join(
                "|",
                "prevision",
                stationId.toString(),
                prevision.date().toString(),
                Double.toString(prevision.temperatureMax()),
                Double.toString(prevision.temperatureMin()),
                Double.toString(prevision.pluiePrevue()),
                Double.toString(prevision.vent()));
        return UUID.nameUUIDFromBytes(values.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String updateId(Long stationId, LocalDate date, String outcome) {
        String values = String.join("|", outcome, stationId.toString(), date.toString());
        return UUID.nameUUIDFromBytes(values.getBytes(StandardCharsets.UTF_8)).toString();
    }
}
