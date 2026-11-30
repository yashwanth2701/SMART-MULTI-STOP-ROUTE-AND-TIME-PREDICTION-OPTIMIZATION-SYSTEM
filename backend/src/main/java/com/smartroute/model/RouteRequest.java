package com.smartroute.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public record RouteRequest(
        @NotNull @Valid Location source,
        @NotEmpty @Size(min = 2, max = 12) @Valid List<Destination> destinations,
        String trafficLevel,
        Double weatherFactor
) {}
