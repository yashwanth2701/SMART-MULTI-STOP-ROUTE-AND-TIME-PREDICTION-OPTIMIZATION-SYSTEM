package com.smartroute.algorithm;

import com.smartroute.model.Destination;
import java.util.*;

public class RouteOptimizer {

    public static class Metrics {
        public final List<Destination> order;
        public final double distanceKm;
        public final double travelMinutes;
        public final double priorityPenalty;
        public final int violations;

        public Metrics(List<Destination> order, double distanceKm, double travelMinutes,
                       double priorityPenalty, int violations) {
            this.order = order;
            this.distanceKm = distanceKm;
            this.travelMinutes = travelMinutes;
            this.priorityPenalty = priorityPenalty;
            this.violations = violations;
        }
    }

    public Metrics optimizeDistance(double[][] distances, double speedKmh, List<Destination> destinations) {
        List<Integer> order = tsp(distances, 0, false, destinations);
        return evaluate(distances, speedKmh, destinations, order, 0);
    }

    public Metrics optimizePriority(double[][] distances, double speedKmh, List<Destination> destinations) {
        List<Integer> order = tsp(distances, 0, true, destinations);
        return evaluate(distances, speedKmh, destinations, order, 1);
    }

    private List<Integer> tsp(double[][] d, int start, boolean priority, List<Destination> dests) {
        int n = d.length;
        int m = n - 1;
        int full = 1 << m;
        double[][] dp = new double[full][m];
        int[][] parent = new int[full][m];
        for (double[] row : dp) Arrays.fill(row, Double.POSITIVE_INFINITY);
        for (int[] row : parent) Arrays.fill(row, -1);

        for (int j = 0; j < m; j++) {
            double penalty = priority ? priorityPenalty(dests.get(j), 1) : 0;
            dp[1 << j][j] = d[start][j + 1] + penalty;
        }

        for (int mask = 1; mask < full; mask++) {
            for (int j = 0; j < m; j++) {
                if ((mask & (1 << j)) == 0 || Double.isInfinite(dp[mask][j])) continue;
                for (int k = 0; k < m; k++) {
                    if ((mask & (1 << k)) != 0) continue;
                    int nm = mask | (1 << k);
                    int rank = Integer.bitCount(nm);
                    double penalty = priority ? priorityPenalty(dests.get(k), rank) : 0;
                    double candidate = dp[mask][j] + d[j + 1][k + 1] + penalty;
                    if (candidate < dp[nm][k]) {
                        dp[nm][k] = candidate;
                        parent[nm][k] = j;
                    }
                }
            }
        }

        int mask = full - 1, last = 0;
        for (int j = 1; j < m; j++) if (dp[mask][j] < dp[mask][last]) last = j;

        LinkedList<Integer> reversed = new LinkedList<>();
        while (last >= 0) {
            reversed.addFirst(last);
            int p = parent[mask][last];
            mask ^= (1 << last);
            last = p;
        }

        List<Integer> result = new ArrayList<>();
        for (Integer i : reversed) result.add(i + 1);
        return result;
    }

    private double priorityPenalty(Destination d, int position) {
        // Higher priority gets a stronger penalty when placed later.
        return Math.max(0, position - 1) * d.priority() * 3.0;
    }

    private Metrics evaluate(double[][] d, double speedKmh, List<Destination> dests,
                            List<Integer> order, double ignored) {
        double km = 0;
        int previous = 0;
        double penalty = 0;
        int violations = 0;
        for (int pos = 0; pos < order.size(); pos++) {
            int idx = order.get(pos);
            km += d[previous][idx];
            Destination dest = dests.get(idx - 1);
            if (pos + 1 > Math.max(1, 6 - dest.priority())) {
                penalty += (pos + 1 - Math.max(1, 6 - dest.priority())) * dest.priority();
                violations++;
            }
            previous = idx;
        }
        double minutes = km / Math.max(1, speedKmh) * 60.0;
        List<Destination> ordered = new ArrayList<>();
        for (int idx : order) ordered.add(dests.get(idx - 1));
        return new Metrics(ordered, km, minutes, penalty, violations);
    }
}
