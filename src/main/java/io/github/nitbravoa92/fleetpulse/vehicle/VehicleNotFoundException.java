package io.github.nitbravoa92.fleetpulse.vehicle;

public class VehicleNotFoundException extends RuntimeException {

    public VehicleNotFoundException(String vehicleCode) {
        super("No vehicle is registered as " + vehicleCode + ".");
    }
}
