package io.github.nitbravoa92.fleetpulse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class FleetTrackingTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer(DockerImageName.parse("mongo:7"));

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private MongoTemplate mongoTemplate;

    @BeforeEach
    void clearCollections() {
        mongoTemplate.remove(new Query(), "vehicles");
        mongoTemplate.remove(new Query(), "pings");
        mongoTemplate.remove(new Query(), "geofences");
        mongoTemplate.remove(new Query(), "alerts");
        mongoTemplate.remove(new Query(), "vehicleFenceStates");
    }

    @Test
    void nearestReturnsTheCloserVehicleFirst() {
        String closer = code("near");
        String farther = code("far");
        register(closer, "Ada");
        register(farther, "Bea");
        assertThat(ping(closer, 40.00, -73.00, dispatcher())).hasStatus(HttpStatus.CREATED);
        assertThat(ping(farther, 41.50, -73.00, dispatcher())).hasStatus(HttpStatus.CREATED);

        MvcTestResult nearest = mvc.get()
                .uri("/api/v1/vehicles/nearest?latitude={latitude}&longitude={longitude}&limit={limit}", 40.05, -73.00, 2)
                .with(dispatcher())
                .exchange();

        assertThat(nearest).hasStatusOk().bodyJson().extractingPath("$[0].vehicleCode").isEqualTo(closer);
        assertThat(nearest).bodyJson().extractingPath("$[1].vehicleCode").isEqualTo(farther);
    }

    @Test
    void pingOutsideAFenceIsListedInAlerts() {
        String vehicleCode = code("van");
        String fenceName = code("depot");
        register(vehicleCode, "Ada");
        assertThat(mvc.post().uri("/api/v1/geofences").with(dispatcher())
                .contentType(MediaType.APPLICATION_JSON)
                .content(geofenceBody(fenceName, 40.0, -73.0, 300))
                .exchange()).hasStatus(HttpStatus.CREATED);
        assertThat(ping(vehicleCode, 42.0, -73.0, dispatcher())).hasStatus(HttpStatus.CREATED);

        MvcTestResult alerts = mvc.get().uri("/api/v1/alerts").with(viewer()).exchange();

        assertThat(alerts).hasStatusOk().bodyText().contains(vehicleCode).contains(fenceName);
    }

    @Test
    void viewerCannotIngestAPing() {
        String vehicleCode = code("view");
        register(vehicleCode, "Ada");

        assertThat(ping(vehicleCode, 40.0, -73.0, viewer())).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void unknownVehicleIsNotFound() {
        assertThat(ping("missing-" + UUID.randomUUID(), 40.0, -73.0, dispatcher()))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void pingCoordinatesOutOfRangeAreUnprocessable() {
        String vehicleCode = code("range");
        register(vehicleCode, "Ada");

        assertThat(ping(vehicleCode, 95.0, -73.0, dispatcher()))
                .hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
    }

    private void register(String vehicleCode, String driverName) {
        assertThat(mvc.post().uri("/api/v1/vehicles").with(dispatcher())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"vehicleCode":"%s","displayName":"%s","driverName":"%s"}
                        """.formatted(vehicleCode, vehicleCode, driverName))
                .exchange()).hasStatus(HttpStatus.CREATED);
    }

    private MvcTestResult ping(String vehicleCode, double latitude, double longitude, RequestPostProcessor user) {
        return mvc.post().uri("/api/v1/vehicles/{vehicleCode}/pings", vehicleCode)
                .with(user)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"latitude\":" + latitude + ",\"longitude\":" + longitude
                        + ",\"speedKph\":35.0,\"headingDegrees\":90.0}")
                .exchange();
    }

    private static String geofenceBody(String fenceName, double latitude, double longitude, double radiusMeters) {
        return "{\"fenceName\":\"" + fenceName + "\",\"latitude\":" + latitude + ",\"longitude\":" + longitude
                + ",\"radiusMeters\":" + radiusMeters + "}";
    }

    private static String code(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static RequestPostProcessor dispatcher() {
        return basic("dispatcher", "dispatcher-secret");
    }

    private static RequestPostProcessor viewer() {
        return basic("viewer", "viewer-secret");
    }

    private static RequestPostProcessor basic(String username, String password) {
        String token = Base64.getEncoder().encodeToString((username + ":" + password).getBytes(StandardCharsets.UTF_8));
        return request -> {
            request.addHeader(HttpHeaders.AUTHORIZATION, "Basic " + token);
            return request;
        };
    }
}
