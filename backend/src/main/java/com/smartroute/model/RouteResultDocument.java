package com.smartroute.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.Instant;

@Document("route_results")
public class RouteResultDocument {
    @Id
    private String id;
    private RouteRequest request;
    private RouteOptimizationResponse result;
    private Instant createdAt = Instant.now();

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public RouteRequest getRequest() { return request; }
    public void setRequest(RouteRequest request) { this.request = request; }
    public RouteOptimizationResponse getResult() { return result; }
    public void setResult(RouteOptimizationResponse result) { this.result = result; }
    public Instant getCreatedAt() { return createdAt; }
}
