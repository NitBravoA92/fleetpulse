package io.github.nitbravoa92.fleetpulse.web;

import io.github.nitbravoa92.fleetpulse.geofence.DuplicateGeofenceException;
import io.github.nitbravoa92.fleetpulse.ping.CoordinatesOutOfRangeException;
import io.github.nitbravoa92.fleetpulse.vehicle.DuplicateVehicleException;
import io.github.nitbravoa92.fleetpulse.vehicle.VehicleNotFoundException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ProblemDetail handleNotFound(VehicleNotFoundException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
        problem.setTitle("Vehicle not found");
        return problem;
    }

    @ExceptionHandler
    ProblemDetail handleCoordinates(CoordinatesOutOfRangeException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, exception.getMessage());
        problem.setTitle("Coordinates out of range");
        return problem;
    }

    @ExceptionHandler({DuplicateVehicleException.class, DuplicateGeofenceException.class, DuplicateKeyException.class})
    ProblemDetail handleDuplicate(RuntimeException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setTitle("Duplicate resource");
        return problem;
    }

    @ExceptionHandler
    ProblemDetail handleBadRequest(IllegalArgumentException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problem.setTitle("Bad request");
        return problem;
    }
}
