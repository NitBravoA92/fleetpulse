package io.github.nitbravoa92.fleetpulse.web;

import java.util.List;

public record FleetSummary(List<CountBucket> vehiclesByStatus, long openAlerts) {
}
