package io.github.nitbravoa92.fleetpulse.alert;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface AlertRepository extends MongoRepository<Alert, String> {

    List<Alert> findAllByOrderByRaisedAtDesc();
}
