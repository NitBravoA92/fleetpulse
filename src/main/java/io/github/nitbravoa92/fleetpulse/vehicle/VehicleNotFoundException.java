package io.github.nitbravoa92.fleetpulse.vehicle;

public class VehicleNotFoundException extends RuntimeException {

    public VehicleNotFoundException(String vehicleCode) {
        super("Unknown vehicle " + vehicleCode);
    }
}
