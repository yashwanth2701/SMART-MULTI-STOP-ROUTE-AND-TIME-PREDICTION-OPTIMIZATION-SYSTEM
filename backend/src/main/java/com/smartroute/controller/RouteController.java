package com.smartroute.controller;

import com.smartroute.model.*;
import com.smartroute.service.RouteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/routes")
public class RouteController {
    private final RouteService service;

    public RouteController(RouteService service) {
        this.service = service;
    }

    @PostMapping("/optimize")
    public ResponseEntity<RouteOptimizationResponse> optimize(@Valid @RequestBody RouteRequest request) {
        return ResponseEntity.ok(service.optimize(request));
    }

    @PostMapping("/training-observations")
    public ResponseEntity<?> addTrainingObservation(@Valid @RequestBody TrainingObservationRequest request) {
        try {
            return ResponseEntity.ok(service.recordTrainingObservation(request));
        } catch (Exception e) {
            return ResponseEntity.status(503).body(java.util.Map.of(
                    "message", "Could not save training observation. Check that the Python ML service is running.",
                    "detail", e.getMessage() == null ? "ML service unavailable" : e.getMessage()
            ));
        }
    }

    @PostMapping("/save")
    public ResponseEntity<RouteResultDocument> save(@Valid @RequestBody RouteRequest request) {
        return ResponseEntity.ok(service.save(request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<RouteResultDocument>> history() {
        return ResponseEntity.ok(service.history());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RouteResultDocument> get(@PathVariable String id) {
        return ResponseEntity.ok(service.get(id));
    }
}
