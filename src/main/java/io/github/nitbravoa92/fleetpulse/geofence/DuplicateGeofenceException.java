package io.github.nitbravoa92.fleetpulse.geofence;

public class DuplicateGeofenceException extends RuntimeException {

    public DuplicateGeofenceException(String fenceName) {
        super("A fence named " + fenceName + " is already drawn.");
    }
}
