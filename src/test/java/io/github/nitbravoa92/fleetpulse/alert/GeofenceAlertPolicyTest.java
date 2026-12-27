package io.github.nitbravoa92.fleetpulse.alert;

import io.github.nitbravoa92.fleetpulse.geofence.DistanceCalculator;
import io.github.nitbravoa92.fleetpulse.geofence.Geofence;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class GeofenceAlertPolicyTest {

    private final GeofenceAlertPolicy policy = new GeofenceAlertPolicy(new DistanceCalculator());
    private final Geofence depot = Geofence.create("depot", new GeoJsonPoint(0.0, 0.0), 1_000);
    private final Instant raisedAt = Instant.parse("2026-12-12T15:00:00Z");

    @Test
    void insideThenOutsideRaisesOneAlertUntilTheVehicleIsAlreadyOutside() {
        GeofenceAlertPolicy.Evaluation inside = policy.evaluate(
                null, "V-1", new GeoJsonPoint(0.0, 0.0), depot, raisedAt);

        assertThat(inside.isInside()).isTrue();
        assertThat(inside.hasLeftFence()).isFalse();
        assertThat(inside.alert()).isNull();

        VehicleFenceState insideState = VehicleFenceState.observed("V-1", "depot", inside.isInside());
        GeofenceAlertPolicy.Evaluation outside = policy.evaluate(
                insideState, "V-1", new GeoJsonPoint(0.0, 0.02), depot, raisedAt);

        assertThat(outside.isInside()).isFalse();
        assertThat(outside.hasLeftFence()).isTrue();
        assertThat(outside.alert()).isNotNull();
        assertThat(outside.alert().getVehicleCode()).isEqualTo("V-1");
        assertThat(outside.alert().getFenceName()).isEqualTo("depot");
        assertThat(outside.alert().getDistanceMeters()).isGreaterThan(depot.getRadiusMeters());

        VehicleFenceState outsideState = VehicleFenceState.observed("V-1", "depot", outside.isInside());
        GeofenceAlertPolicy.Evaluation stillOutside = policy.evaluate(
                outsideState, "V-1", new GeoJsonPoint(0.0, 0.03), depot, raisedAt);

        assertThat(stillOutside.isInside()).isFalse();
        assertThat(stillOutside.hasLeftFence()).isFalse();
        assertThat(stillOutside.alert()).isNull();
    }
}
