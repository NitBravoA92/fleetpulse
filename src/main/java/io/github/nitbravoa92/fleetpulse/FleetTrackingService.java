package io.github.nitbravoa92.fleetpulse;

import io.github.nitbravoa92.fleetpulse.alert.Alert;
import io.github.nitbravoa92.fleetpulse.alert.AlertRepository;
import io.github.nitbravoa92.fleetpulse.alert.GeofenceAlertPolicy;
import io.github.nitbravoa92.fleetpulse.alert.GeofenceAlertPolicy.Evaluation;
import io.github.nitbravoa92.fleetpulse.alert.VehicleFenceState;
import io.github.nitbravoa92.fleetpulse.alert.VehicleFenceStateRepository;
import io.github.nitbravoa92.fleetpulse.geofence.DuplicateGeofenceException;
import io.github.nitbravoa92.fleetpulse.geofence.Geofence;
import io.github.nitbravoa92.fleetpulse.geofence.GeofenceRepository;
import io.github.nitbravoa92.fleetpulse.ping.GeoRange;
import io.github.nitbravoa92.fleetpulse.ping.Ping;
import io.github.nitbravoa92.fleetpulse.ping.PingRepository;
import io.github.nitbravoa92.fleetpulse.realtime.PingBroadcast;
import io.github.nitbravoa92.fleetpulse.web.CountBucket;
import io.github.nitbravoa92.fleetpulse.web.FleetSummary;
import io.github.nitbravoa92.fleetpulse.vehicle.DuplicateVehicleException;
import io.github.nitbravoa92.fleetpulse.vehicle.Vehicle;
import io.github.nitbravoa92.fleetpulse.vehicle.VehicleNotFoundException;
import io.github.nitbravoa92.fleetpulse.vehicle.VehicleRepository;
import io.github.nitbravoa92.fleetpulse.vehicle.VehicleStatus;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.query.NearQuery;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
public class FleetTrackingService {

    private final VehicleRepository vehicleRepository;
    private final PingRepository pingRepository;
    private final GeofenceRepository geofenceRepository;
    private final VehicleFenceStateRepository vehicleFenceStateRepository;
    private final AlertRepository alertRepository;
    private final GeofenceAlertPolicy geofenceAlertPolicy;
    private final MongoTemplate mongoTemplate;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public FleetTrackingService(VehicleRepository vehicleRepository,
                                PingRepository pingRepository,
                                GeofenceRepository geofenceRepository,
                                VehicleFenceStateRepository vehicleFenceStateRepository,
                                AlertRepository alertRepository,
                                GeofenceAlertPolicy geofenceAlertPolicy,
                                MongoTemplate mongoTemplate,
                                ApplicationEventPublisher eventPublisher,
                                Clock clock) {
        this.vehicleRepository = vehicleRepository;
        this.pingRepository = pingRepository;
        this.geofenceRepository = geofenceRepository;
        this.vehicleFenceStateRepository = vehicleFenceStateRepository;
        this.alertRepository = alertRepository;
        this.geofenceAlertPolicy = geofenceAlertPolicy;
        this.mongoTemplate = mongoTemplate;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    public Vehicle registerVehicle(String vehicleCode, String displayName, String driverName) {
        if (vehicleRepository.existsByVehicleCode(vehicleCode)) {
            throw new DuplicateVehicleException(vehicleCode);
        }
        try {
            return vehicleRepository.save(Vehicle.register(vehicleCode, displayName, driverName));
        } catch (DuplicateKeyException exception) {
            throw new DuplicateVehicleException(vehicleCode);
        }
    }

    public List<Vehicle> listVehicles() {
        return vehicleRepository.findAll();
    }

    public Vehicle renameVehicle(String vehicleCode, String displayName, String driverName) {
        Vehicle vehicle = requireVehicle(vehicleCode);
        vehicle.rename(displayName, driverName);
        return vehicleRepository.save(vehicle);
    }

    public Vehicle markOffline(String vehicleCode) {
        Vehicle vehicle = requireVehicle(vehicleCode);
        vehicle.markOffline();
        return vehicleRepository.save(vehicle);
    }

    public Vehicle markAvailable(String vehicleCode) {
        Vehicle vehicle = requireVehicle(vehicleCode);
        vehicle.markAvailable();
        return vehicleRepository.save(vehicle);
    }

    public FleetSummary summarize() {
        List<Vehicle> vehicles = vehicleRepository.findAll();
        List<CountBucket> byStatus = Arrays.stream(VehicleStatus.values())
                .map(status -> new CountBucket(status.name(), status.label(),
                        vehicles.stream().filter(vehicle -> vehicle.getStatus() == status).count()))
                .toList();
        return new FleetSummary(byStatus, alertRepository.count());
    }

    private Vehicle requireVehicle(String vehicleCode) {
        return vehicleRepository.findByVehicleCode(vehicleCode)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleCode));
    }

    public Ping ingestPing(String vehicleCode, double latitude, double longitude,
                           double speedKph, double headingDegrees, Instant recordedAt) {
        GeoRange.requireValid(latitude, longitude);
        Vehicle vehicle = vehicleRepository.findByVehicleCode(vehicleCode)
                .orElseThrow(() -> new VehicleNotFoundException(vehicleCode));
        Instant when = recordedAt == null ? clock.instant() : recordedAt;
        GeoJsonPoint location = new GeoJsonPoint(longitude, latitude);
        vehicle.recordPosition(location, when);
        vehicleRepository.save(vehicle);
        Ping ping = pingRepository.save(Ping.capture(vehicleCode, when, location, speedKph, headingDegrees));
        evaluateFences(vehicleCode, location, when);
        eventPublisher.publishEvent(new PingBroadcast(
                vehicleCode,
                latitude,
                longitude,
                speedKph,
                headingDegrees,
                when,
                vehicle.getStatus(),
                vehicle.getStatus().label()));
        return ping;
    }

    public List<Vehicle> findNearestVehicles(double latitude, double longitude, int limit) {
        GeoRange.requireValid(latitude, longitude);
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be at least 1");
        }
        NearQuery query = NearQuery.near(new GeoJsonPoint(longitude, latitude)).spherical(true).limit(limit);
        List<Vehicle> vehicles = new ArrayList<>();
        mongoTemplate.geoNear(query, Vehicle.class).forEach(result -> vehicles.add(result.getContent()));
        return vehicles;
    }

    public Geofence createGeofence(String fenceName, double latitude, double longitude, double radiusMeters) {
        GeoRange.requireValid(latitude, longitude);
        if (radiusMeters <= 0 || Double.isNaN(radiusMeters) || Double.isInfinite(radiusMeters)) {
            throw new IllegalArgumentException("radiusMeters must be greater than zero");
        }
        if (geofenceRepository.existsByFenceName(fenceName)) {
            throw new DuplicateGeofenceException(fenceName);
        }
        try {
            return geofenceRepository.save(Geofence.create(fenceName, new GeoJsonPoint(longitude, latitude), radiusMeters));
        } catch (DuplicateKeyException exception) {
            throw new DuplicateGeofenceException(fenceName);
        }
    }

    public List<Alert> listOpenAlerts() {
        return alertRepository.findAllByOrderByRaisedAtDesc();
    }

    private void evaluateFences(String vehicleCode, GeoJsonPoint location, Instant raisedAt) {
        for (Geofence fence : geofenceRepository.findAll()) {
            VehicleFenceState previous = vehicleFenceStateRepository
                    .findByVehicleCodeAndFenceName(vehicleCode, fence.getFenceName())
                    .orElse(null);
            Evaluation evaluation = geofenceAlertPolicy.evaluate(previous, vehicleCode, location, fence, raisedAt);
            VehicleFenceState state = previous == null
                    ? VehicleFenceState.observed(vehicleCode, fence.getFenceName(), evaluation.isInside())
                    : previous;
            state.markInside(evaluation.isInside());
            vehicleFenceStateRepository.save(state);
            if (evaluation.hasLeftFence() && evaluation.alert() != null) {
                alertRepository.save(evaluation.alert());
            }
        }
    }
}
