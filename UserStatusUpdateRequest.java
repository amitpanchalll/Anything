package com.hotel.booking.payload;

public class UserStatusUpdateRequest {
    private boolean active;

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
