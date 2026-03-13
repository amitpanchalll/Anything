package com.hotel.booking.payload;

import java.time.LocalDateTime;

public class ComplaintActionDto {
    private Long id;
    private Long staffId;
    private String staffName;
    private String actionDescription;
    private LocalDateTime actionDate;

    public ComplaintActionDto() {}

    public ComplaintActionDto(Long id, Long staffId, String staffName, String actionDescription, LocalDateTime actionDate) {
        this.id = id;
        this.staffId = staffId;
        this.staffName = staffName;
        this.actionDescription = actionDescription;
        this.actionDate = actionDate;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getStaffId() {
        return staffId;
    }

    public void setStaffId(Long staffId) {
        this.staffId = staffId;
    }

    public String getStaffName() {
        return staffName;
    }

    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }

    public String getActionDescription() {
        return actionDescription;
    }

    public void setActionDescription(String actionDescription) {
        this.actionDescription = actionDescription;
    }

    public LocalDateTime getActionDate() {
        return actionDate;
    }

    public void setActionDate(LocalDateTime actionDate) {
        this.actionDate = actionDate;
    }
}
