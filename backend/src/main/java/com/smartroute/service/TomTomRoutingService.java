package com.smartroute.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriUtils;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TomTomRoutingService {
    private final String apiKey;
    private final RestClient client = RestClient.builder().build();

    public TomTomRoutingService(@Value("${tomtom.routing.api-key:}") String apiKey) {
        this.apiKey = apiKey == null ? "" : apiKey.trim();
    }

    public Estimate estimate(Point origin, List<Point> orderedStops) {
        if (apiKey.isBlank()) return Estimate.unavailable("NOT_CONFIGURED",
                "Set TOMTOM_API_KEY in the backend environment to enable TomTom ETA.");
        if (orderedStops == null || orderedStops.isEmpty())
            return Estimate.unavailable("NO_STOPS", "No destination stops were provided.");

        String locations = java.util.stream.Stream.concat(java.util.stream.Stream.of(origin), orderedStops.stream())
                .map(p -> p.latitude() + "," + p.longitude()).collect(Collectors.joining(":"));
        String path = UriUtils.encodePathSegment(locations, StandardCharsets.UTF_8);
        String uri = "https://api.tomtom.com/routing/1/calculateRoute/" + path
                + "/json?key=" + UriUtils.encodeQueryParam(apiKey, StandardCharsets.UTF_8)
                + "&traffic=true&departAt=now&routeType=fastest&travelMode=car&computeTravelTimeFor=all";
        try {
            JsonNode body = client.get().uri(uri).retrieve().body(JsonNode.class);
            JsonNode summary = body == null ? null : body.path("routes").path(0).path("summary");
            if (summary == null || summary.isMissingNode() || summary.isEmpty())
                return Estimate.unavailable("NO_ROUTE", "TomTom did not return a route summary.");
            double live = summary.path("travelTimeInSeconds").asDouble(0);
            double noTraffic = summary.path("noTrafficTravelTimeInSeconds").asDouble(0);
            double meters = summary.path("lengthInMeters").asDouble(0);
            double delay = summary.path("trafficDelayInSeconds").asDouble(0);
            if (live <= 0) return Estimate.unavailable("INVALID_RESPONSE", "TomTom returned an invalid duration.");
            return new Estimate(round(live/60), noTraffic > 0 ? round(noTraffic/60) : null,
                    meters > 0 ? round(meters/1000) : null, round(delay/60), "AVAILABLE",
                    "Traffic-aware ETA from TomTom using the priority-aware stop order.");
        } catch (Exception e) {
            String msg = e.getMessage() == null ? "Unknown TomTom API error" : e.getMessage();
            msg = msg.replaceAll("(?i)(key=)[^&\\\\s]+", "$1[redacted]");
            return Estimate.unavailable("API_ERROR", "TomTom request failed. Check API key, Routing API access and quota. " + msg);
        }
    }
    private double round(double v) { return Math.round(v*100.0)/100.0; }
    public record Point(double latitude, double longitude) {}
    public record Estimate(Double durationMinutes, Double noTrafficDurationMinutes,
            Double distanceKm, Double trafficDelayMinutes, String status, String message) {
        static Estimate unavailable(String s, String m) { return new Estimate(null,null,null,null,s,m); }
    }
}
