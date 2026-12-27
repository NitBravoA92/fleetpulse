package io.github.nitbravoa92.fleetpulse.vehicle;

import io.github.nitbravoa92.fleetpulse.FleetTrackingService;
import io.github.nitbravoa92.fleetpulse.ping.Ping;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Tag(name = "Vehicles")
@RestController
@RequestMapping("/api/v1/vehicles")
class VehicleController {

    private final FleetTrackingService fleetTrackingService;

    VehicleController(FleetTrackingService fleetTrackingService) {
        this.fleetTrackingService = fleetTrackingService;
    }

    @Operation(summary = "Register a vehicle")
    @PostMapping
    ResponseEntity<VehicleResponse> register(@Valid @RequestBody RegisterVehicleRequest request) {
        Vehicle vehicle = fleetTrackingService.registerVehicle(
                request.vehicleCode().strip(),
                request.displayName().strip(),
                request.driverName().strip());
        return ResponseEntity.status(HttpStatus.CREATED).body(VehicleResponse.from(vehicle));
    }

    @Operation(summary = "Rename a vehicle and its driver")
    @PutMapping("/{vehicleCode}")
    VehicleResponse rename(@PathVariable String vehicleCode, @Valid @RequestBody RenameVehicleRequest request) {
        Vehicle vehicle = fleetTrackingService.renameVehicle(
                vehicleCode.strip(),
                request.displayName().strip(),
                request.driverName().strip());
        return VehicleResponse.from(vehicle);
    }

    @Operation(summary = "Mark a vehicle offline")
    @PostMapping("/{vehicleCode}/offline")
    VehicleResponse offline(@PathVariable String vehicleCode) {
        return VehicleResponse.from(fleetTrackingService.markOffline(vehicleCode.strip()));
    }

    @Operation(summary = "Mark a vehicle available")
    @PostMapping("/{vehicleCode}/availability")
    VehicleResponse available(@PathVariable String vehicleCode) {
        return VehicleResponse.from(fleetTrackingService.markAvailable(vehicleCode.strip()));
    }

    @Operation(summary = "List vehicles")
    @GetMapping
    List<VehicleResponse> list() {
        return fleetTrackingService.listVehicles().stream().map(VehicleResponse::from).toList();
    }

    @Operation(summary = "Ingest a vehicle ping")
    @PostMapping("/{vehicleCode}/pings")
    ResponseEntity<PingResponse> ingest(@PathVariable String vehicleCode, @Valid @RequestBody IngestPingRequest request) {
        Ping ping = fleetTrackingService.ingestPing(
                vehicleCode.strip(),
                request.latitude(),
                request.longitude(),
                request.speedKph(),
                request.headingDegrees(),
                request.recordedAt());
        return ResponseEntity.status(HttpStatus.CREATED).body(PingResponse.from(ping));
    }

    @Operation(summary = "Find the nearest vehicles")
    @GetMapping("/nearest")
    List<VehicleResponse> nearest(@RequestParam double latitude,
                                  @RequestParam double longitude,
                                  @RequestParam int limit) {
        if (limit < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "limit must be at least 1");
        }
        return fleetTrackingService.findNearestVehicles(latitude, longitude, limit).stream()
                .map(VehicleResponse::from)
                .toList();
    }

    record RenameVehicleRequest(
            @NotBlank @Size(max = 80) String displayName,
            @NotBlank @Size(max = 80) String driverName) {
    }

    record RegisterVehicleRequest(
            @NotBlank @Size(max = 40) String vehicleCode,
            @NotBlank @Size(max = 80) String displayName,
            @NotBlank @Size(max = 80) String driverName) {
    }

    record IngestPingRequest(
            @NotNull Double latitude,
            @NotNull Double longitude,
            @NotNull @PositiveOrZero Double speedKph,
            @NotNull Double headingDegrees,
            Instant recordedAt) {
    }

    record VehicleResponse(String vehicleCode, String displayName, String driverName, VehicleStatus status,
                           String statusLabel, Double latitude, Double longitude, Instant lastPingAt) {

        static VehicleResponse from(Vehicle vehicle) {
            GeoJsonPoint location = vehicle.getLocation();
            Double latitude = location == null ? null : location.getY();
            Double longitude = location == null ? null : location.getX();
            return new VehicleResponse(vehicle.getVehicleCode(), vehicle.getDisplayName(), vehicle.getDriverName(),
                    vehicle.getStatus(), vehicle.getStatus().label(), latitude, longitude, vehicle.getLastPingAt());
        }
    }

    record PingResponse(String vehicleCode, Instant recordedAt, double latitude, double longitude,
                        double speedKph, double headingDegrees) {

        static PingResponse from(Ping ping) {
            return new PingResponse(ping.getVehicleCode(), ping.getRecordedAt(), ping.getLocation().getY(),
                    ping.getLocation().getX(), ping.getSpeedKph(), ping.getHeadingDegrees());
        }
    }
}
