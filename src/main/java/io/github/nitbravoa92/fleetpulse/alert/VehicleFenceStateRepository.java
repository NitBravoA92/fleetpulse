package io.github.nitbravoa92.fleetpulse.alert;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface VehicleFenceStateRepository extends MongoRepository<VehicleFenceState, String> {

    Optional<VehicleFenceState> findByVehicleCodeAndFenceName(String vehicleCode, String fenceName);
}
