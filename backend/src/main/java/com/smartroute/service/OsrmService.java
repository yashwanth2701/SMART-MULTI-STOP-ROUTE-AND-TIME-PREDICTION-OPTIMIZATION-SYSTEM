package com.smartroute.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartroute.model.Location;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class OsrmService {
    private final RestClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public OsrmService(@Value("${routing.osrm-url}") String baseUrl) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
    }

    public double[][] getDistanceMatrix(List<Location> points) {
        String coordinates = points.stream().map(p -> p.longitude() + "," + p.latitude()).reduce((a,b) -> a + ";" + b).orElseThrow();
        String json = client.get().uri("/table/v1/driving/" + coordinates + "?annotations=distance").retrieve().body(String.class);
        try {
            JsonNode matrix = mapper.readTree(json).get("distances");
            int n = points.size(); double[][] result = new double[n][n];
            for (int i=0;i<n;i++) for (int j=0;j<n;j++) result[i][j] = matrix.get(i).get(j).asDouble() / 1000.0;
            return result;
        } catch (Exception e) { throw new IllegalStateException("Unable to read routing service response", e); }
    }

    public RouteSummary getRouteSummary(List<Location> points) {
        String coordinates = points.stream()
                .map(p -> p.longitude() + "," + p.latitude())
                .reduce((a, b) -> a + ";" + b).orElseThrow();
        String json = client.get()
                .uri("/route/v1/driving/" + coordinates + "?overview=false&steps=false")
                .retrieve().body(String.class);
        try {
            JsonNode route = mapper.readTree(json).path("routes").get(0);
            return new RouteSummary(
                    route.path("distance").asDouble() / 1000.0,
                    route.path("duration").asDouble() / 60.0
            );
        } catch (Exception e) {
            throw new IllegalStateException("Unable to read OSRM route summary", e);
        }
    }

    public record RouteSummary(double distanceKm, double durationMinutes) {}

    public List<List<Double>> getRouteGeometry(List<Location> points) {
        String coordinates = points.stream().map(p -> p.longitude() + "," + p.latitude()).reduce((a,b) -> a + ";" + b).orElseThrow();
        String json = client.get().uri("/route/v1/driving/" + coordinates + "?overview=full&geometries=geojson&steps=true").retrieve().body(String.class);
        try {
            JsonNode geometry = mapper.readTree(json).path("routes").get(0).path("geometry").path("coordinates");
            List<List<Double>> result = new ArrayList<>();
            for (JsonNode point : geometry) result.add(List.of(point.get(1).asDouble(), point.get(0).asDouble()));
            return result;
        } catch (Exception e) { throw new IllegalStateException("Unable to read road geometry from routing service", e); }
    }
}
