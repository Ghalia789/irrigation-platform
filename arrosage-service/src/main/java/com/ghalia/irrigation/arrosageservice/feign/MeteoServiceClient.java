package com.ghalia.irrigation.arrosageservice.feign;

import com.ghalia.irrigation.arrosageservice.dto.PrevisionMeteoResponse;
import java.time.LocalDate;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = "meteo-service")
public interface MeteoServiceClient {
    @GetMapping("/stations/{id}/previsions")
    List<PrevisionMeteoResponse> previsions(
            @PathVariable("id") Long stationId,
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to);
}
