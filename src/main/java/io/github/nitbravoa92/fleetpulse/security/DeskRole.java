package io.github.nitbravoa92.fleetpulse.security;

import java.util.Arrays;

public enum DeskRole {
    DISPATCHER("Dispatcher"),
    VIEWER("Viewer");

    private final String label;

    DeskRole(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static String labelFor(String code) {
        return Arrays.stream(values())
                .filter(role -> role.name().equals(code))
                .map(DeskRole::label)
                .findFirst()
                .orElse("Signed in");
    }
}
