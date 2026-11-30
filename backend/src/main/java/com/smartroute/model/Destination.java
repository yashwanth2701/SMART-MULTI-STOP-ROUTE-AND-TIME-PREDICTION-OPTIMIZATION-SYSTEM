package com.smartroute.model;

public record Destination(
        String name,
        double latitude,
        double longitude,
        int priority
) {}
