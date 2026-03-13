package com.hotel.booking.controller;

import com.hotel.booking.entity.ComplaintStatus;
import com.hotel.booking.payload.ApiResponse;
import com.hotel.booking.payload.ComplaintDto;
import com.hotel.booking.payload.ComplaintRequest;
import com.hotel.booking.service.ComplaintService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/complaints")
public class ComplaintController {

    private final ComplaintService complaintService;

    public ComplaintController(ComplaintService complaintService) {
        this.complaintService = complaintService;
    }

    // US011: Customer creates complaint
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    public ResponseEntity<ApiResponse> createComplaint(@Valid @RequestBody ComplaintRequest complaintRequest) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        ComplaintDto complaintDto = complaintService.createComplaint(authentication.getName(), complaintRequest);
        return new ResponseEntity<>(new ApiResponse(true, "Complaint registered successfully. Reference: " + complaintDto.getReference(), complaintDto), HttpStatus.CREATED);
    }

    // US012: Customer views their own complaints
    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/my-complaints")
    public ResponseEntity<Page<ComplaintDto>> getMyComplaints(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ResponseEntity.ok(complaintService.getCustomerComplaints(authentication.getName(), page, size, sortBy, sortDir));
    }

    // US022: Admin views all complaints
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<ComplaintDto>> getAllComplaints(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(complaintService.getAllComplaints(status, page, size, sortBy, sortDir));
    }

    // US022: Admin assigns staff to complaint
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{complaintId}/assign")
    public ResponseEntity<ApiResponse> assignStaff(
            @PathVariable(name = "complaintId") Long complaintId,
            @RequestParam(name = "staffId") Long staffId,
            @RequestParam(name = "expectedResolutionDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime expectedResolutionDate
    ) {
        ComplaintDto complaintDto = complaintService.assignStaffToComplaint(complaintId, staffId, expectedResolutionDate);
        return ResponseEntity.ok(new ApiResponse(true, "Complaint assigned to staff successfully.", complaintDto));
    }

    // US023: Staff views their assigned complaints
    @PreAuthorize("hasRole('STAFF')")
    @GetMapping("/assigned")
    public ResponseEntity<Page<ComplaintDto>> getAssignedComplaints(
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "10") int size,
            @RequestParam(name = "sortBy", defaultValue = "createdAt") String sortBy,
            @RequestParam(name = "sortDir", defaultValue = "desc") String sortDir
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ResponseEntity.ok(complaintService.getStaffComplaints(authentication.getName(), status, page, size, sortBy, sortDir));
    }

    // US023: Staff/Admin updates complaint status/adds notes
    @PreAuthorize("hasAnyRole('STAFF', 'ADMIN')")
    @PutMapping("/{complaintId}/status")
    public ResponseEntity<ApiResponse> updateComplaintStatus(
            @PathVariable(name = "complaintId") Long complaintId,
            @RequestParam(name = "status") ComplaintStatus status,
            @RequestParam(name = "actionNotes", required = false) String actionNotes
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        ComplaintDto complaintDto = complaintService.updateComplaintStatus(complaintId, authentication.getName(), status, actionNotes);
        return ResponseEntity.ok(new ApiResponse(true, "Complaint status updated successfully.", complaintDto));
    }
}
