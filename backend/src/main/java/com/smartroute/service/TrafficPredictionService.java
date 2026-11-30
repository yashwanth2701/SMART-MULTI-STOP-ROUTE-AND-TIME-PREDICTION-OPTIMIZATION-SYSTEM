package com.smartroute.service;

import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;

@Service
public class TrafficPredictionService {

    public Prediction predict(WeatherService.WeatherData weather) {
        LocalDateTime now = LocalDateTime.now();
        int hour = now.getHour();
        DayOfWeek day = now.getDayOfWeek();
        boolean weekend = day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;

        double score = 20.0;

        // Time-of-day baseline.
        if (hour >= 7 && hour <= 10) score += 35;
        else if (hour >= 17 && hour <= 21) score += 40;
        else if (hour >= 11 && hour <= 16) score += 15;

        // Weekend adjustment.
        if (weekend) score -= 10;

        // Current weather adjustment.
        score += Math.min(20, weather.precipitationProbability() * 0.20);
        score += Math.min(10, weather.windSpeedKmh() / 8.0);

        String level;
        if (score >= 70) level = "HIGH";
        else if (score >= 45) level = "MEDIUM";
        else level = "LOW";

        double confidence = Math.min(95, 65 + Math.abs(score - 50) * 0.45);

        return new Prediction(level, round(score), round(confidence));
    }

    public record Prediction(String level, double score, double confidence) {}

    private double round(double x) {
        return Math.round(x * 100.0) / 100.0;
    }
}
