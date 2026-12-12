package io.github.nitbravoa92.fleetpulse.alert;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Document(collection = "alerts")
public class Alert {

    @Id
    private String id;

    private String vehicleCode;

    private String fenceName;

    private Instant raisedAt;

    private double distanceMeters;

    private String message;

    @PersistenceCreator
    public Alert(String id, String vehicleCode, String fenceName, Instant raisedAt,
                 double distanceMeters, String message) {
        this.id = id;
        this.vehicleCode = vehicleCode;
        this.fenceName = fenceName;
        this.raisedAt = raisedAt;
        this.distanceMeters = distanceMeters;
        this.message = message;
    }

    public static Alert raised(String vehicleCode, String fenceName, Instant raisedAt, double distanceMeters) {
        String message = vehicleCode + " left " + fenceName;
        return new Alert(null, vehicleCode, fenceName, raisedAt, distanceMeters, message);
    }

    public String getId() {
        return id;
    }

    public String getVehicleCode() {
        return vehicleCode;
    }

    public String getFenceName() {
        return fenceName;
    }

    public Instant getRaisedAt() {
        return raisedAt;
    }

    public double getDistanceMeters() {
        return distanceMeters;
    }

    public String getMessage() {
        return message;
    }
}
