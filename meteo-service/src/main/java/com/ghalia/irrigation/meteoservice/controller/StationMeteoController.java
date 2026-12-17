package com.ghalia.irrigation.meteoservice.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ghalia.irrigation.meteoservice.dto.PrevisionResponse;
import com.ghalia.irrigation.meteoservice.dto.StationMeteoRequest;
import com.ghalia.irrigation.meteoservice.dto.StationMeteoResponse;
import com.ghalia.irrigation.meteoservice.service.PrevisionService;
import com.ghalia.irrigation.meteoservice.service.StationMeteoService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/stations")
@Tag(name = "Stations météo", description = "Gestion des stations météo et de leurs prévisions")
public class StationMeteoController {

    @Autowired
    private StationMeteoService stationService;

    @Autowired
    private PrevisionService previsionService;

    @Operation(summary = "Créer une station", description = "Enregistre une nouvelle station météo")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Station créée"),
        @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content)
    })
    @PostMapping
    public ResponseEntity<StationMeteoResponse> creer(@Valid @RequestBody StationMeteoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stationService.creer(request));
    }

    @Operation(summary = "Lister les stations", description = "Retourne toutes les stations enregistrées")
    @ApiResponse(responseCode = "200", description = "Liste des stations")
    @GetMapping
    public ResponseEntity<List<StationMeteoResponse>> lister() {
        return ResponseEntity.ok(stationService.lister());
    }

    @Operation(summary = "Obtenir une station", description = "Retourne une station par son identifiant")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Station trouvée"),
        @ApiResponse(responseCode = "404", description = "Station introuvable", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<StationMeteoResponse> get(
            @Parameter(description = "Identifiant de la station") @PathVariable Long id) {
        return ResponseEntity.ok(stationService.get(id));
    }

    @Operation(summary = "Modifier une station", description = "Met à jour les informations d'une station existante")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Station mise à jour"),
        @ApiResponse(responseCode = "400", description = "Données invalides", content = @Content),
        @ApiResponse(responseCode = "404", description = "Station introuvable", content = @Content)
    })
    @PutMapping("/{id}")
    public ResponseEntity<StationMeteoResponse> modifier(
            @Parameter(description = "Identifiant de la station") @PathVariable Long id,
            @Valid @RequestBody StationMeteoRequest request) {
        return ResponseEntity.ok(stationService.modifier(id, request));
    }

    @Operation(summary = "Supprimer une station", description = "Supprime une station et toutes ses prévisions associées")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Station supprimée"),
        @ApiResponse(responseCode = "404", description = "Station introuvable", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(
            @Parameter(description = "Identifiant de la station") @PathVariable Long id) {
        stationService.supprimer(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
        summary = "Rafraîchir les prévisions",
        description = "Interroge Open-Meteo pour les 7 prochains jours et met à jour les prévisions de la station"
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Prévisions mises à jour"),
        @ApiResponse(responseCode = "404", description = "Station introuvable", content = @Content)
    })
    @PostMapping("/{id}/previsions/refresh")
    public ResponseEntity<List<PrevisionResponse>> rafraichir(
            @Parameter(description = "Identifiant de la station") @PathVariable Long id) {
        return ResponseEntity.ok(previsionService.rafraichir(id));
    }

    @Operation(
        summary = "Lister les prévisions",
        description = "Retourne les prévisions d'une station. Filtrage optionnel par plage de dates (format ISO : yyyy-MM-dd)"
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Liste des prévisions"),
        @ApiResponse(responseCode = "404", description = "Station introuvable", content = @Content)
    })
    @GetMapping("/{id}/previsions")
    public ResponseEntity<List<PrevisionResponse>> previsions(
            @Parameter(description = "Identifiant de la station") @PathVariable Long id,
            @Parameter(description = "Date de début (yyyy-MM-dd)", schema = @Schema(type = "string", format = "date"))
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Date de fin (yyyy-MM-dd)", schema = @Schema(type = "string", format = "date"))
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return ResponseEntity.ok(previsionService.lister(id, from, to));
    }
}
