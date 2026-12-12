package io.github.nitbravoa92.fleetpulse.ping;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "pings")
public class Ping {

    @Id
    private String id;

    private String vehicleCode;

    private Instant recordedAt;

    private GeoJsonPoint location;

    private double speedKph;

    private double headingDegrees;

    @PersistenceCreator
    public Ping(String id, String vehicleCode, Instant recordedAt, GeoJsonPoint location,
                double speedKph, double headingDegrees) {
        this.id = id;
        this.vehicleCode = vehicleCode;
        this.recordedAt = recordedAt;
        this.location = location;
        this.speedKph = speedKph;
        this.headingDegrees = headingDegrees;
    }

    public static Ping capture(String vehicleCode, Instant recordedAt, GeoJsonPoint location,
                               double speedKph, double headingDegrees) {
        return new Ping(null, vehicleCode, recordedAt, location, speedKph, headingDegrees);
    }

    public String getId() {
        return id;
    }

    public String getVehicleCode() {
        return vehicleCode;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public GeoJsonPoint getLocation() {
        return location;
    }

    public double getSpeedKph() {
        return speedKph;
    }

    public double getHeadingDegrees() {
        return headingDegrees;
    }
}
