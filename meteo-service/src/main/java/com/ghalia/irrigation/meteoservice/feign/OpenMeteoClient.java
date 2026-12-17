package com.ghalia.irrigation.meteoservice.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.ghalia.irrigation.meteoservice.dto.OpenMeteoResponse;

@FeignClient(name = "open-meteo", url = "https://api.open-meteo.com")
public interface OpenMeteoClient {

    @GetMapping("/v1/forecast")
    OpenMeteoResponse getForecast(
            @RequestParam("latitude") double latitude,
            @RequestParam("longitude") double longitude,
            @RequestParam("daily") String daily,
            @RequestParam("timezone") String timezone,
            @RequestParam("forecast_days") int forecastDays);
    
}