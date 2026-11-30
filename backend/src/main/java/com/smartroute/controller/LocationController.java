package com.smartroute.controller;

import com.smartroute.dto.GeocodeResponse;
import com.smartroute.dto.GeocodeSuggestion;
import com.smartroute.service.GeocodingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {
    private final GeocodingService service;

    public LocationController(GeocodingService service) {
        this.service = service;
    }

    @PostMapping("/geocode")
    public ResponseEntity<GeocodeResponse> geocode(@RequestParam String query) {
        return ResponseEntity.ok(service.geocode(query));
    }

    @GetMapping("/search")
    public ResponseEntity<List<GeocodeSuggestion>> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "8") int limit) {
        return ResponseEntity.ok(service.search(query, limit));
    }
}
