package io.github.nitbravoa92.fleetpulse.alert;

import io.github.nitbravoa92.fleetpulse.FleetTrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@Tag(name = "Alerts")
@RestController
@RequestMapping("/api/v1/alerts")
class AlertController {

    private final FleetTrackingService fleetTrackingService;

    AlertController(FleetTrackingService fleetTrackingService) {
        this.fleetTrackingService = fleetTrackingService;
    }

    @Operation(summary = "List open geofence alerts")
    @GetMapping
    List<AlertResponse> list() {
        return fleetTrackingService.listOpenAlerts().stream().map(AlertResponse::from).toList();
    }

    record AlertResponse(String vehicleCode, String fenceName, Instant raisedAt, double distanceMeters, String message) {

        static AlertResponse from(Alert alert) {
            return new AlertResponse(alert.getVehicleCode(), alert.getFenceName(), alert.getRaisedAt(),
                    alert.getDistanceMeters(), alert.getMessage());
        }
    }
}
