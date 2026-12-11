package com.chargequeue.algorithm;

import org.springframework.stereotype.Component;

/**
 * Computes great-circle (Haversine) distance between two WGS84 coordinates.
 * Used for initial geographical radius filtering before road routing is evaluated.
 */
@Component
public class HaversineCalculator {

    private static final double EARTH_RADIUS_KM = 6371.0;

    public double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round(EARTH_RADIUS_KM * c * 100.0) / 100.0;
    }

    /**
     * Minimum approximate distance in km from a point to a polyline route.
     */
    public double minDistanceToPolylineKm(double lat, double lon, java.util.List<double[]> polyline) {
        if (polyline == null || polyline.isEmpty()) {
            return Double.MAX_VALUE;
        }
        double min = Double.MAX_VALUE;
        for (double[] pt : polyline) {
            if (pt.length >= 2) {
                double d = distanceKm(lat, lon, pt[0], pt[1]);
                if (d < min) {
                    min = d;
                }
            }
        }
        return min;
    }
}
