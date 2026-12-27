package io.github.nitbravoa92.fleetpulse.realtime;

import io.github.nitbravoa92.fleetpulse.vehicle.VehicleStatus;

import java.time.Instant;

public record PingBroadcast(
        String vehicleCode,
        double latitude,
        double longitude,
        double speedKph,
        double headingDegrees,
        Instant recordedAt,
        VehicleStatus status,
        String statusLabel) {
}
