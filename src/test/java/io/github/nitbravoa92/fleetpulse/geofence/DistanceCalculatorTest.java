package io.github.nitbravoa92.fleetpulse.geofence;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DistanceCalculatorTest {

    private final DistanceCalculator distanceCalculator = new DistanceCalculator();

    @Test
    void oneDegreeOfLatitudeIsAboutOneHundredElevenKilometres() {
        double meters = distanceCalculator.calculateMeters(0.0, 0.0, 1.0, 0.0);

        assertThat(meters).isBetween(110_000.0, 112_000.0);
    }
}
