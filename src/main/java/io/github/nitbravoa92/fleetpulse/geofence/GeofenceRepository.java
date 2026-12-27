package io.github.nitbravoa92.fleetpulse.geofence;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface GeofenceRepository extends MongoRepository<Geofence, String> {

    boolean existsByFenceName(String fenceName);
}
