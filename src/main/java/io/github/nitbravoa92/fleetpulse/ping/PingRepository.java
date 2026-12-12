package io.github.nitbravoa92.fleetpulse.ping;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface PingRepository extends MongoRepository<Ping, String> {
}
