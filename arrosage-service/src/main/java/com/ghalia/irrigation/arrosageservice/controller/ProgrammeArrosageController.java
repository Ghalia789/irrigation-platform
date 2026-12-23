package com.ghalia.irrigation.arrosageservice.controller;

import com.ghalia.irrigation.arrosageservice.dto.DecisionResponse;
import com.ghalia.irrigation.arrosageservice.dto.JournalRequest;
import com.ghalia.irrigation.arrosageservice.dto.JournalResponse;
import com.ghalia.irrigation.arrosageservice.dto.ProgrammeRequest;
import com.ghalia.irrigation.arrosageservice.dto.ProgrammeResponse;
import com.ghalia.irrigation.arrosageservice.service.AjustementMeteoService;
import com.ghalia.irrigation.arrosageservice.service.ProgrammeArrosageService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/programmes")
@Tag(name = "Programmes d'arrosage")
public class ProgrammeArrosageController {
    @Autowired
    private ProgrammeArrosageService programmeService;

    @Autowired
    private AjustementMeteoService ajustementMeteoService;

    @PostMapping
    public ResponseEntity<ProgrammeResponse> creer(@Valid @RequestBody ProgrammeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(programmeService.creer(request));
    }

    @GetMapping
    public ResponseEntity<List<ProgrammeResponse>> lister() {
        return ResponseEntity.ok(programmeService.lister());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgrammeResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(programmeService.get(id));
    }

    @PostMapping("/{id}/ajustement")
    public ResponseEntity<DecisionResponse> ajusterAvecMeteo(@PathVariable Long id) {
        return ajustementMeteoService.ajuster(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @GetMapping("/{id}/journal")
    public ResponseEntity<List<JournalResponse>> journal(@PathVariable Long id) {
        return ResponseEntity.ok(programmeService.journal(id));
    }

    @GetMapping("/{id}/decisions")
    public ResponseEntity<List<DecisionResponse>> decisions(@PathVariable Long id) {
        return ResponseEntity.ok(programmeService.decisions(id));
    }

    @PostMapping("/{id}/executions")
    public ResponseEntity<JournalResponse> enregistrerExecution(
            @PathVariable Long id,
            @Valid @RequestBody JournalRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(programmeService.enregistrerExecution(id, request));
    }
}
