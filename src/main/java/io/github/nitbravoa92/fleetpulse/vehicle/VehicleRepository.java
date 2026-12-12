package io.github.nitbravoa92.fleetpulse.vehicle;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.Optional;

public interface VehicleRepository extends MongoRepository<Vehicle, String> {

    Optional<Vehicle> findByVehicleCode(String vehicleCode);

    boolean existsByVehicleCode(String vehicleCode);
}
