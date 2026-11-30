package com.smartroute.model;

public record WeatherInfo(
        double temperatureC,
        double precipitationProbability,
        double windSpeedKmh,
        int weatherCode,
        String condition
) {}
