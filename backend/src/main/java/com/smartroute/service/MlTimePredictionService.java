package com.smartroute.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.LocalDateTime;
import com.smartroute.model.MlInputFeatures;

@Service
public class MlTimePredictionService {
    private final RestClient client;

    public MlTimePredictionService(@Value("${ml-service.url:http://localhost:8001}") String baseUrl) {
        this.client = RestClient.builder().baseUrl(baseUrl).build();
    }

    public Prediction predict(double distanceKm,
                              double osrmDurationMinutes,
                              WeatherService.WeatherData weather,
                              int stopsCount) {
        LocalDateTime now = LocalDateTime.now();
        Request request = new Request(
                distanceKm,
                osrmDurationMinutes,
                weather.temperatureC(),
                weather.precipitationMm(),
                weather.windSpeedKmh(),
                weather.precipitationProbability(),
                now.getHour(),
                now.getDayOfWeek().getValue(),
                stopsCount
        );
        try {
            Response response = client.post()
                    .uri("/predict")
                    .body(request)
                    .retrieve()
                    .body(Response.class);
            if (response == null) {
                return fallback(osrmDurationMinutes, "ML service returned an empty response.", toFeatures(request));
            }
            return new Prediction(
                    response.predictedMinutes(),
                    response.modelTrained(),
                    response.status(),
                    response.message(),
                    toFeatures(request)
            );
        } catch (Exception e) {
            return fallback(osrmDurationMinutes,
                    "ML service unavailable; showing OSRM base duration. Start ml-service to enable predictions.",
                    toFeatures(request));
        }
    }

    private Prediction fallback(double minutes, String message, MlInputFeatures input) {
        return new Prediction(minutes, false, "OSRM_BASELINE", message, input);
    }

    public record Request(
            double distance_km,
            double osrm_duration_min,
            double temperature_c,
            double precipitation_mm,
            double wind_speed_kmh,
            double precipitation_probability,
            int hour,
            int day_of_week,
            int stops_count
    ) {}

    public record Response(double predictedMinutes, boolean modelTrained, String status, String message) {}

    public ObservationResult recordObservation(MlInputFeatures features, double googleMapsDurationMinutes) {
        ObservationRequest request = new ObservationRequest(
                features.distance_km(), features.osrm_duration_min(), features.temperature_c(),
                features.precipitation_mm(), features.wind_speed_kmh(),
                features.precipitation_probability(), features.hour(), features.day_of_week(),
                features.stops_count(), googleMapsDurationMinutes
        );
        return client.post().uri("/observations").body(request).retrieve().body(ObservationResult.class);
    }

    private MlInputFeatures toFeatures(Request request) {
        return new MlInputFeatures(request.distance_km(), request.osrm_duration_min(),
                request.temperature_c(), request.precipitation_mm(), request.wind_speed_kmh(),
                request.precipitation_probability(), request.hour(), request.day_of_week(),
                request.stops_count());
    }

    public record ObservationRequest(double distance_km, double osrm_duration_min,
            double temperature_c, double precipitation_mm, double wind_speed_kmh,
            double precipitation_probability, int hour, int day_of_week, int stops_count,
            double google_maps_duration_min) {}
    public record ObservationResult(boolean saved, int total_observations, String message) {}
    public record Prediction(double predictedMinutes, boolean modelTrained, String status,
            String message, MlInputFeatures input) {}
}
