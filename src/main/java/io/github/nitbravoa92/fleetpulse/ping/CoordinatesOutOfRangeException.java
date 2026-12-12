package io.github.nitbravoa92.fleetpulse.ping;

public class CoordinatesOutOfRangeException extends RuntimeException {

    public CoordinatesOutOfRangeException() {
        super("Latitude must be between -90 and 90 and longitude between -180 and 180");
    }
}
