package io.github.nitbravoa92.fleetpulse.vehicle;

public class DuplicateVehicleException extends RuntimeException {

    public DuplicateVehicleException(String vehicleCode) {
        super("Vehicle " + vehicleCode + " is already registered");
    }
}
