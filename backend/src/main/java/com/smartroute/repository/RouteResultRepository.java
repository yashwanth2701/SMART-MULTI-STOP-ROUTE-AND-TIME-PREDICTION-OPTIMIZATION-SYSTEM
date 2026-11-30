package com.smartroute.repository;

import com.smartroute.model.RouteResultDocument;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface RouteResultRepository extends MongoRepository<RouteResultDocument, String> {}
