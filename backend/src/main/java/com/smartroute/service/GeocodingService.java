package com.smartroute.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartroute.dto.GeocodeResponse;
import com.smartroute.dto.GeocodeSuggestion;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class GeocodingService {
    private final RestClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public GeocodingService(@Value("${geocoding.nominatim-url}") String baseUrl) {
        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("User-Agent", "SmartRouteCapstone/1.0")
                .build();
    }

    public GeocodeResponse geocode(String query) {
        List<GeocodeSuggestion> results = search(query, 1);
        if (results.isEmpty()) {
            throw new IllegalArgumentException("Location not found: " + query);
        }
        GeocodeSuggestion first = results.get(0);
        return new GeocodeResponse(first.name(), first.latitude(), first.longitude());
    }

    public List<GeocodeSuggestion> search(String query, int limit) {
        if (query == null || query.isBlank()) return List.of();
        try {
            String q = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
            int safeLimit = Math.max(1, Math.min(limit, 10));
            String body = client.get()
                    .uri("/search?q=" + q + "&format=json&addressdetails=1&limit=" + safeLimit)
                    .retrieve()
                    .body(String.class);

            JsonNode root = mapper.readTree(body);
            if (!root.isArray()) return List.of();

            List<GeocodeSuggestion> results = new ArrayList<>();
            for (JsonNode item : root) {
                String displayName = item.path("display_name").asText("");
                if (displayName.isBlank()) continue;

                String type = item.path("type").asText("");
                results.add(new GeocodeSuggestion(
                        displayName,
                        item.path("lat").asDouble(),
                        item.path("lon").asDouble(),
                        type
                ));
            }
            return results;
        } catch (Exception e) {
            throw new IllegalStateException("Geocoding failed: " + e.getMessage(), e);
        }
    }
}
