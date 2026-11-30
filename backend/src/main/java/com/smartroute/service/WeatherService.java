package com.smartroute.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class WeatherService {
    private final RestClient client = RestClient.builder()
            .baseUrl("https://api.open-meteo.com")
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    public WeatherData current(double latitude, double longitude) {
        String body = client.get()
                .uri(uri -> uri.path("/v1/forecast")
                        .queryParam("latitude", latitude)
                        .queryParam("longitude", longitude)
                        .queryParam("current",
                                "temperature_2m,precipitation,weather_code,wind_speed_10m")
                        .queryParam("hourly", "precipitation_probability")
                        .queryParam("forecast_days", 1)
                        .queryParam("timezone", "auto")
                        .build())
                .retrieve().body(String.class);
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode c = root.path("current");
            double rainProbability = 0.0;
            JsonNode hourly = root.path("hourly").path("precipitation_probability");
            if (hourly.isArray() && !hourly.isEmpty()) {
                rainProbability = hourly.get(0).asDouble();
            }
            return new WeatherData(
                    c.path("temperature_2m").asDouble(),
                    c.path("precipitation").asDouble(),
                    c.path("wind_speed_10m").asDouble(),
                    c.path("weather_code").asInt(),
                    rainProbability
            );
        } catch (Exception e) {
            throw new IllegalStateException("Unable to parse weather response", e);
        }
    }

    public record WeatherData(
            double temperatureC,
            double precipitationMm,
            double windSpeedKmh,
            int weatherCode,
            double precipitationProbability
    ) {}
}
