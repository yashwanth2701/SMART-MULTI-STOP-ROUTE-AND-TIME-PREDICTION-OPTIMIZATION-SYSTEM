package com.smartroute.service;

import com.smartroute.algorithm.RouteOptimizer;
import com.smartroute.model.*;
import com.smartroute.repository.RouteResultRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RouteService {
    private final OsrmService osrm;
    private final WeatherService weatherService;
    private final TrafficPredictionService trafficPredictionService;
    private final MlTimePredictionService mlTimePredictionService;
    private final TomTomRoutingService tomTomRoutingService;
    private final RouteResultRepository repository;
    private final RouteOptimizer optimizer = new RouteOptimizer();

    public RouteService(OsrmService osrm,
                        WeatherService weatherService,
                        TrafficPredictionService trafficPredictionService,
                        MlTimePredictionService mlTimePredictionService,
                        TomTomRoutingService tomTomRoutingService,
                        RouteResultRepository repository) {
        this.osrm = osrm;
        this.weatherService = weatherService;
        this.trafficPredictionService = trafficPredictionService;
        this.mlTimePredictionService = mlTimePredictionService;
        this.tomTomRoutingService = tomTomRoutingService;
        this.repository = repository;
    }

    public RouteOptimizationResponse optimize(RouteRequest request) {
        List<Location> points = new ArrayList<>();
        points.add(request.source());
        request.destinations().forEach(d ->
                points.add(new Location(d.name(), d.latitude(), d.longitude())));

        double[][] distances = osrm.getDistanceMatrix(points);

        // Use the actual current weather at the route origin.
        WeatherService.WeatherData weather =
                weatherService.current(request.source().latitude(), request.source().longitude());

        // Predict current traffic from time/day + current weather.
        TrafficPredictionService.Prediction traffic =
                trafficPredictionService.predict(weather);

        double speed = switch (traffic.level()) {
            case "LOW" -> 42.0;
            case "HIGH" -> 24.0;
            default -> 32.0;
        };

        RouteOptimizer.Metrics distance =
                optimizer.optimizeDistance(distances, speed, request.destinations());
        RouteOptimizer.Metrics priority =
                optimizer.optimizePriority(distances, speed, request.destinations());

        // Weather becomes a model input rather than a manually selected factor.
        double weatherFactor = 1.0;
        weatherFactor += Math.min(0.20, weather.precipitationProbability() / 500.0);
        weatherFactor += Math.min(0.10, weather.windSpeedKmh() / 300.0);

        double trafficFactor = switch (traffic.level()) {
            case "LOW" -> 1.0;
            case "HIGH" -> 1.35;
            default -> 1.15;
        };

        double predicted = priority.distanceKm / 35.0 * 60.0
                * trafficFactor * weatherFactor;

        List<Location> priorityPoints = new ArrayList<>();
        priorityPoints.add(request.source());
        for (Destination d : priority.order) {
            priorityPoints.add(new Location(d.name(), d.latitude(), d.longitude()));
        }
        List<List<Double>> geometry = osrm.getRouteGeometry(priorityPoints);
        OsrmService.RouteSummary osrmSummary = osrm.getRouteSummary(priorityPoints);
        MlTimePredictionService.Prediction mlPrediction = mlTimePredictionService.predict(
                osrmSummary.distanceKm(),
                osrmSummary.durationMinutes(),
                weather,
                priority.order.size()
        );
        String googleMapsUrl = buildGoogleMapsUrl(request.source(), priority.order);
        List<TomTomRoutingService.Point> orderedStops = priority.order.stream()
                .map(d -> new TomTomRoutingService.Point(d.latitude(), d.longitude())).toList();
        TomTomRoutingService.Estimate tomTomEstimate = tomTomRoutingService.estimate(
                new TomTomRoutingService.Point(request.source().latitude(), request.source().longitude()),
                orderedStops);

        return new RouteOptimizationResponse(
                distance.order, priority.order,
                round(distance.distanceKm), round(priority.distanceKm),
                round(distance.travelMinutes), round(priority.travelMinutes),
                round(distance.priorityPenalty), round(priority.priorityPenalty),
                distance.violations, priority.violations,
                traffic.level(), traffic.score(), traffic.confidence(),
                weather.temperatureC(), weather.precipitationMm(),
                weather.windSpeedKmh(), weather.precipitationProbability(),
                weather.weatherCode(), round(weatherFactor),
                round(mlPrediction.predictedMinutes()), geometry, googleMapsUrl,
                "The existing optimizer determines the priority-aware stop order. TomTom calculates a separate traffic-aware ETA for that exact order. Google Maps opens the same ordered stops.",
                round(osrmSummary.durationMinutes()), mlPrediction.modelTrained(),
                mlPrediction.status(), mlPrediction.message(), mlPrediction.input(),
                tomTomEstimate.durationMinutes(), tomTomEstimate.noTrafficDurationMinutes(),
                tomTomEstimate.distanceKm(), tomTomEstimate.trafficDelayMinutes(),
                tomTomEstimate.status(), tomTomEstimate.message()
        );
    }

    public MlTimePredictionService.ObservationResult recordTrainingObservation(TrainingObservationRequest request) {
        return mlTimePredictionService.recordObservation(request.features(), request.googleMapsDurationMin());
    }

    public RouteResultDocument save(RouteRequest request) {
        RouteResultDocument doc = new RouteResultDocument();
        doc.setRequest(request);
        doc.setResult(optimize(request));
        return repository.save(doc);
    }

    public List<RouteResultDocument> history() {
        return repository.findAll();
    }

    public RouteResultDocument get(String id) {
        return repository.findById(id).orElseThrow(() ->
                new NoSuchElementException("Route not found"));
    }

    private String buildGoogleMapsUrl(Location source, List<Destination> orderedStops) {
        if (orderedStops == null || orderedStops.isEmpty()) {
            return "https://www.google.com/maps";
        }

        Destination last = orderedStops.get(orderedStops.size() - 1);
        StringBuilder waypoints = new StringBuilder();
        for (int i = 0; i < orderedStops.size() - 1; i++) {
            if (i > 0) waypoints.append("|");
            Destination d = orderedStops.get(i);
            waypoints.append(d.latitude()).append(",").append(d.longitude());
        }

        String url = "https://www.google.com/maps/dir/?api=1"
                + "&origin=" + source.latitude() + "," + source.longitude()
                + "&destination=" + last.latitude() + "," + last.longitude()
                + "&travelmode=driving";

        if (waypoints.length() > 0) {
            url += "&waypoints=" + waypoints;
        }
        return url;
    }

    private double round(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
