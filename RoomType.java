package com.hotel.booking.entity;

public enum RoomType {
    STANDARD,
    DELUXE,
    SUITE,
    SUPREME,
    PRESIDENTIAL;

    @com.fasterxml.jackson.annotation.JsonCreator
    public static RoomType fromString(String value) {
        if (value == null) return null;
        try {
            return RoomType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            // Log or handle unknown values if needed, or return a default/null
            return null; 
        }
    }
}
