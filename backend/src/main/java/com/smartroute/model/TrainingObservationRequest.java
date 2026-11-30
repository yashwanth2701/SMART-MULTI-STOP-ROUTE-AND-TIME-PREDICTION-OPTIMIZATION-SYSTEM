package com.smartroute.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record TrainingObservationRequest(
        @NotNull @Valid MlInputFeatures features,
        @DecimalMin(value = "0.01", message = "Google Maps duration must be greater than zero")
        double googleMapsDurationMin
) {}
