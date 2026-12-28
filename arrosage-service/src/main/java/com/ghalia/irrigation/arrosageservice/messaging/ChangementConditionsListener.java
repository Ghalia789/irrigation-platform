package com.ghalia.irrigation.arrosageservice.messaging;

import com.ghalia.irrigation.arrosageservice.config.WeatherRabbitConfiguration;
import com.ghalia.irrigation.arrosageservice.dto.ChangementConditionsEvent;
import com.ghalia.irrigation.arrosageservice.dto.MiseAJourMeteo;
import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteo;
import com.ghalia.irrigation.arrosageservice.model.ProgrammeArrosage;
import com.ghalia.irrigation.arrosageservice.model.StatutProgramme;
import com.ghalia.irrigation.arrosageservice.repository.ProgrammeArrosageRepository;
import com.ghalia.irrigation.arrosageservice.service.ProgrammeArrosageService;
import com.ghalia.irrigation.arrosageservice.service.WeatherUpdateId;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class ChangementConditionsListener {
    private final ProgrammeArrosageRepository programmeRepository;
    private final ProgrammeArrosageService programmeService;

    public ChangementConditionsListener(
            ProgrammeArrosageRepository programmeRepository,
            ProgrammeArrosageService programmeService) {
        this.programmeRepository = programmeRepository;
        this.programmeService = programmeService;
    }

    @RabbitListener(queues = WeatherRabbitConfiguration.QUEUE_NAME)
    public void recevoir(ChangementConditionsEvent event) {
        if (event.schemaVersion() != 1) {
            throw new IllegalArgumentException(
                    "Version de ChangementConditions non prise en charge : " + event.schemaVersion());
        }
        if (event.stationId() == null || event.forecastDate() == null) {
            throw new IllegalArgumentException("La station et la date de prévision sont obligatoires");
        }

        LocalDateTime start = event.forecastDate().atStartOfDay();
        List<ProgrammeArrosage> programmes = programmeRepository
                .findByStationIdAndDatePlanifieeGreaterThanEqualAndDatePlanifieeLessThanAndStatutIn(
                        event.stationId(),
                        start,
                        start.plusDays(1),
                        List.of(StatutProgramme.PLANIFIE, StatutProgramme.REPORTE));

        String updateId = WeatherUpdateId.fromForecast(
                event.stationId(),
                event.forecastDate(),
                event.rainMm(),
                event.temperatureMaxC(),
                event.windKmh());
        MiseAJourMeteo miseAJour = new MiseAJourMeteo(
                updateId,
                new PrevisionMeteo(
                        event.forecastDate(),
                        event.rainMm(),
                        event.temperatureMaxC(),
                        event.windKmh()));

        for (ProgrammeArrosage programme : programmes) {
            programmeService.appliquerMiseAJourMeteo(programme.getId(), miseAJour);
        }
    }
}
