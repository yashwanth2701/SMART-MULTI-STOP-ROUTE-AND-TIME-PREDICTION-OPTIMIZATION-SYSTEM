package com.smartroute.algorithm;

import com.smartroute.model.Destination;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RouteOptimizerTest {
    @Test
    void priorityAwareReturnsAllStops() {
        List<Destination> ds = List.of(
                new Destination("A", 0, 0, 5),
                new Destination("B", 0, 0, 1),
                new Destination("C", 0, 0, 3)
        );
        double[][] d = {
                {0, 5, 1, 2},
                {5, 0, 3, 4},
                {1, 3, 0, 2},
                {2, 4, 2, 0}
        };
        RouteOptimizer.Metrics result = new RouteOptimizer().optimizePriority(d, 30, ds);
        assertEquals(3, result.order.size());
    }
}
