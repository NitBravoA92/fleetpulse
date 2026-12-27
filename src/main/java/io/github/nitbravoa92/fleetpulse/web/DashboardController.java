package io.github.nitbravoa92.fleetpulse.web;

import io.github.nitbravoa92.fleetpulse.FleetTrackingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
class DashboardController {

    private final FleetTrackingService fleetTrackingService;

    DashboardController(FleetTrackingService fleetTrackingService) {
        this.fleetTrackingService = fleetTrackingService;
    }

    @GetMapping
    FleetSummary summary() {
        return fleetTrackingService.summarize();
    }
}
