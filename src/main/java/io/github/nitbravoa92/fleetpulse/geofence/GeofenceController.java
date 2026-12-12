package io.github.nitbravoa92.fleetpulse.geofence;

import io.github.nitbravoa92.fleetpulse.FleetTrackingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Geofences")
@RestController
@RequestMapping("/api/v1/geofences")
class GeofenceController {

    private final FleetTrackingService fleetTrackingService;

    GeofenceController(FleetTrackingService fleetTrackingService) {
        this.fleetTrackingService = fleetTrackingService;
    }

    @Operation(summary = "Create a geofence")
    @PostMapping
    ResponseEntity<GeofenceResponse> create(@Valid @RequestBody CreateGeofenceRequest request) {
        Geofence fence = fleetTrackingService.createGeofence(
                request.fenceName().strip(),
                request.latitude(),
                request.longitude(),
                request.radiusMeters());
        return ResponseEntity.status(HttpStatus.CREATED).body(GeofenceResponse.from(fence));
    }

    record CreateGeofenceRequest(
            @NotBlank @Size(max = 80) String fenceName,
            @NotNull Double latitude,
            @NotNull Double longitude,
            @NotNull @Positive Double radiusMeters) {
    }

    record GeofenceResponse(String fenceName, double latitude, double longitude, double radiusMeters) {

        static GeofenceResponse from(Geofence fence) {
            return new GeofenceResponse(fence.getFenceName(), fence.getCenter().getY(), fence.getCenter().getX(),
                    fence.getRadiusMeters());
        }
    }
}
