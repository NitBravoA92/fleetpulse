package io.github.nitbravoa92.fleetpulse.geofence;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.mongodb.core.geo.GeoJsonPoint;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "geofences")
public class Geofence {

    @Id
    private String id;

    @Indexed(unique = true)
    private String fenceName;

    private GeoJsonPoint center;

    private double radiusMeters;

    @PersistenceCreator
    public Geofence(String id, String fenceName, GeoJsonPoint center, double radiusMeters) {
        this.id = id;
        this.fenceName = fenceName;
        this.center = center;
        this.radiusMeters = radiusMeters;
    }

    public static Geofence create(String fenceName, GeoJsonPoint center, double radiusMeters) {
        return new Geofence(null, fenceName, center, radiusMeters);
    }

    public String getId() {
        return id;
    }

    public String getFenceName() {
        return fenceName;
    }

    public GeoJsonPoint getCenter() {
        return center;
    }

    public double getRadiusMeters() {
        return radiusMeters;
    }
}
