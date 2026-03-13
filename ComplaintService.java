package com.hotel.booking.service;

import com.hotel.booking.entity.ComplaintStatus;
import com.hotel.booking.payload.ComplaintDto;
import com.hotel.booking.payload.ComplaintRequest;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;

public interface ComplaintService {

    // US011: Register Complaint (Customer)
    ComplaintDto createComplaint(String username, ComplaintRequest complaintRequest);

    // US012: View own complaints (Customer)
    Page<ComplaintDto> getCustomerComplaints(String username, int page, int size, String sortBy, String sortDir);

    // US022: View all complaints & Assign Staff (Admin)
    Page<ComplaintDto> getAllComplaints(String status, int page, int size, String sortBy, String sortDir);
    ComplaintDto assignStaffToComplaint(Long complaintId, Long staffId, LocalDateTime expectedResolutionDate);
    
    // US023: Staff views assigned complaints
    Page<ComplaintDto> getStaffComplaints(String username, String status, int page, int size, String sortBy, String sortDir);

    // US023: Staff updates complaint status and adds action notes
    ComplaintDto updateComplaintStatus(Long complaintId, String username, ComplaintStatus status, String actionNotes);
}
