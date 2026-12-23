package com.ghalia.irrigation.arrosageservice.service;

import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteoResponse;
import com.ghalia.irrigation.arrosageservice.feign.MeteoServiceClient;
import java.time.LocalDate;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;

@Service
public class MeteoForecastClient {
    private static final String CIRCUIT_BREAKER_NAME = "meteo-service";

    @Autowired
    private MeteoServiceClient meteoServiceClient;

    @Autowired
    private CircuitBreakerFactory<?, ?> circuitBreakerFactory;

    public FetchResult previsions(Long stationId, LocalDate date) {
        return circuitBreakerFactory.create(CIRCUIT_BREAKER_NAME).run(
                () -> FetchResult.success(
                        meteoServiceClient.previsions(stationId, date, date)),
                failure -> FetchResult.unavailable(formatFailure(failure)));
    }

    private String formatFailure(Throwable failure) {
        Throwable rootCause = failure;
        while (rootCause.getCause() != null) {
            rootCause = rootCause.getCause();
        }
        String detail = rootCause.getMessage();
        if (detail == null || detail.isBlank()) {
            detail = rootCause.getClass().getSimpleName();
        }
        return "Météo indisponible : " + detail;
    }

    public record FetchResult(List<PrevisionMeteoResponse> previsions, String erreur) {
        public static FetchResult success(List<PrevisionMeteoResponse> previsions) {
            return new FetchResult(previsions, null);
        }

        public static FetchResult unavailable(String erreur) {
            return new FetchResult(List.of(), erreur);
        }

        public boolean indisponible() {
            return erreur != null;
        }
    }
}
