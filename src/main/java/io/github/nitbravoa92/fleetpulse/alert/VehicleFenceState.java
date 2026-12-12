package io.github.nitbravoa92.fleetpulse.alert;

import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "vehicleFenceStates")
@CompoundIndex(name = "vehicle_fence", def = "{'vehicleCode': 1, 'fenceName': 1}", unique = true)
public class VehicleFenceState {

    @Id
    private String id;

    private String vehicleCode;

    private String fenceName;

    @Field("isInside")
    private boolean isInside;

    @PersistenceCreator
    public VehicleFenceState(String id, String vehicleCode, String fenceName, boolean isInside) {
        this.id = id;
        this.vehicleCode = vehicleCode;
        this.fenceName = fenceName;
        this.isInside = isInside;
    }

    public static VehicleFenceState observed(String vehicleCode, String fenceName, boolean isInside) {
        return new VehicleFenceState(null, vehicleCode, fenceName, isInside);
    }

    public void markInside(boolean isInside) {
        this.isInside = isInside;
    }

    public String getId() {
        return id;
    }

    public String getVehicleCode() {
        return vehicleCode;
    }

    public String getFenceName() {
        return fenceName;
    }

    public boolean isInside() {
        return isInside;
    }
}
