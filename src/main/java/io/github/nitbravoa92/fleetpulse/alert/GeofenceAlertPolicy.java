package io.github.nitbravoa92.fleetpulse.alert;

import io.github.nitbravoa92.fleetpulse.geofence.DistanceCalculator;
import io.github.nitbravoa92.fleetpulse.geofence.Geofence;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class GeofenceAlertPolicy {

    private final DistanceCalculator distanceCalculator;

    public GeofenceAlertPolicy(DistanceCalculator distanceCalculator) {
        this.distanceCalculator = distanceCalculator;
    }

    public Evaluation evaluate(VehicleFenceState previous, String vehicleCode, GeoJsonPoint location,
                               Geofence fence, Instant raisedAt) {
        double distanceMeters = distanceCalculator.calculateMeters(
                location.getY(),
                location.getX(),
                fence.getCenter().getY(),
                fence.getCenter().getX());
        boolean isInside = distanceMeters <= fence.getRadiusMeters();
        boolean wasInsideOrUnknown = previous == null || previous.isInside();
        boolean hasLeftFence = wasInsideOrUnknown && !isInside;
        Alert alert = hasLeftFence
                ? Alert.raised(vehicleCode, fence.getFenceName(), raisedAt, distanceMeters)
                : null;
        return new Evaluation(isInside, hasLeftFence, distanceMeters, alert);
    }

    public record Evaluation(boolean isInside, boolean hasLeftFence, double distanceMeters, Alert alert) {
    }
}
