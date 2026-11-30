package com.smartroute.model;

/** Exact feature values sent to the Python ML service. */
public record MlInputFeatures(
        double distance_km, double osrm_duration_min, double temperature_c,
        double precipitation_mm, double wind_speed_kmh, double precipitation_probability,
        int hour, int day_of_week, int stops_count
) {}
