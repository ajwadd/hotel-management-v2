package com.hotel.model.enums;

public enum RoomType {
    SINGLE("Simple"),
    DOUBLE("Double"),
    SUITE("Suite"),
    DELUXE("Deluxe");

    private final String label;

    RoomType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
