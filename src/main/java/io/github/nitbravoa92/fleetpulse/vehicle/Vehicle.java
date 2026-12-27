package io.github.nitbravoa92.fleetpulse.vehicle;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexType;
import org.springframework.data.mongodb.core.index.GeoSpatialIndexed;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "vehicles")
public class Vehicle {

    @Id
    private String id;

    @Indexed(unique = true)
    private String vehicleCode;

    private String displayName;

    private String driverName;

    private VehicleStatus status;

    @GeoSpatialIndexed(type = GeoSpatialIndexType.GEO_2DSPHERE)
    private GeoJsonPoint location;

    private Instant lastPingAt;

    @PersistenceCreator
    public Vehicle(String id, String vehicleCode, String displayName, String driverName,
                   VehicleStatus status, GeoJsonPoint location, Instant lastPingAt) {
        this.id = id;
        this.vehicleCode = vehicleCode;
        this.displayName = displayName;
        this.driverName = driverName;
        this.status = status;
        this.location = location;
        this.lastPingAt = lastPingAt;
    }

    public static Vehicle register(String vehicleCode, String displayName, String driverName) {
        return new Vehicle(null, vehicleCode, displayName, driverName, VehicleStatus.AVAILABLE, null, null);
    }

    public void rename(String displayName, String driverName) {
        this.displayName = displayName;
        this.driverName = driverName;
    }

    public void markOffline() {
        this.status = VehicleStatus.OFFLINE;
    }

    public void markAvailable() {
        this.status = VehicleStatus.AVAILABLE;
    }

    public void recordPosition(GeoJsonPoint location, Instant recordedAt) {
        this.location = location;
        this.lastPingAt = recordedAt;
        this.status = VehicleStatus.ON_ROUTE;
    }

    public String getId() {
        return id;
    }

    public String getVehicleCode() {
        return vehicleCode;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDriverName() {
        return driverName;
    }

    public VehicleStatus getStatus() {
        return status;
    }

    public GeoJsonPoint getLocation() {
        return location;
    }

    public Instant getLastPingAt() {
        return lastPingAt;
    }
}
