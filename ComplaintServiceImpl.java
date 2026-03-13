package com.hotel.booking.service.impl;

import com.hotel.booking.entity.*;
import com.hotel.booking.exception.BadRequestException;
import com.hotel.booking.exception.ResourceNotFoundException;
import com.hotel.booking.payload.ComplaintDto;
import com.hotel.booking.payload.ComplaintRequest;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.ComplaintActionRepository;
import com.hotel.booking.repository.ComplaintRepository;
import com.hotel.booking.repository.UserRepository;
import com.hotel.booking.service.ComplaintService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;

@Service
@Transactional
public class ComplaintServiceImpl implements ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintActionRepository complaintActionRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;

    public ComplaintServiceImpl(ComplaintRepository complaintRepository, 
                                ComplaintActionRepository complaintActionRepository, 
                                UserRepository userRepository,
                                BookingRepository bookingRepository) {
        this.complaintRepository = complaintRepository;
        this.complaintActionRepository = complaintActionRepository;
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public ComplaintDto createComplaint(String username, ComplaintRequest complaintRequest) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Complaint complaint = new Complaint();
        complaint.setCustomer(user);
        complaint.setCategory(complaintRequest.getCategory());
        complaint.setTitle(complaintRequest.getTitle());
        complaint.setDescription(complaintRequest.getDescription());
        complaint.setContactPreference(complaintRequest.getPreferredContactMethod());
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setComplaintReference("CMP-" + System.currentTimeMillis());

        if (complaintRequest.getBookingId() != null) {
            Booking booking = bookingRepository.findById(complaintRequest.getBookingId())
                    .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
            complaint.setBooking(booking);
        }

        Complaint savedComplaint = complaintRepository.save(complaint);
        return mapToDto(savedComplaint);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ComplaintDto> getCustomerComplaints(String username, int page, int size, String sortBy, String sortDir) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Complaint> complaints = complaintRepository.findByCustomer(user, pageable);
        return complaints.map(this::mapToDto);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ComplaintDto> getAllComplaints(String statusStr, int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Complaint> complaints = complaintRepository.findAll(pageable);
        return complaints.map(this::mapToDto);
    }

    @Override
    public ComplaintDto assignStaffToComplaint(Long complaintId, Long staffId, LocalDateTime expectedResolutionDate) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));

        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff not found"));

        if (staff.getRole() != Role.ROLE_STAFF) {
            throw new BadRequestException("User must have STAFF role.");
        }

        complaint.setAssignedStaff(staff);
        complaint.setStatus(ComplaintStatus.IN_PROGRESS);
        if (expectedResolutionDate != null) {
            complaint.setExpectedResolutionDate(expectedResolutionDate.toLocalDate());
        }

        Complaint updatedComplaint = complaintRepository.save(complaint);
        ComplaintAction action = new ComplaintAction(updatedComplaint, staff, "Assigned to staff by Admin");
        complaintActionRepository.save(action);

        return mapToDto(updatedComplaint);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ComplaintDto> getStaffComplaints(String username, String status, int page, int size, String sortBy, String sortDir) {
        User staff = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("Staff member not found"));

        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Complaint> complaints = complaintRepository.findByAssignedStaff(staff, pageable);
        return complaints.map(this::mapToDto);
    }

    @Override
    public ComplaintDto updateComplaintStatus(Long complaintId, String username, ComplaintStatus status, String actionNotes) {
        Complaint complaint = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
                
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (user.getRole() != Role.ROLE_ADMIN && (complaint.getAssignedStaff() == null || !complaint.getAssignedStaff().getId().equals(user.getId()))) {
             throw new BadRequestException("You are not assigned to this complaint.");
        }

        complaint.setStatus(status);
        if (actionNotes != null && !actionNotes.isEmpty()) {
            complaint.setResolutionNotes(actionNotes);
            
            // Record action
            ComplaintAction action = new ComplaintAction(complaint, user, actionNotes);
            complaintActionRepository.save(action);
        }

        Complaint savedComplaint = complaintRepository.save(complaint);
        return mapToDto(savedComplaint);
    }

    private ComplaintDto mapToDto(Complaint complaint) {
        if (complaint == null) return null;
        
        ComplaintDto dto = new ComplaintDto();
        dto.setId(complaint.getId());
        dto.setReference(complaint.getComplaintReference());
        
        try {
            if (complaint.getCustomer() != null) {
                dto.setCustomerId(complaint.getCustomer().getId());
            }
            if (complaint.getBooking() != null) {
                dto.setBookingId(complaint.getBooking().getId());
            }
            if (complaint.getAssignedStaff() != null) {
                dto.setAssignedStaffId(complaint.getAssignedStaff().getId());
            }
        } catch (Exception e) {
            // Ignore lazy loading errors
        }
        
        dto.setCategory(complaint.getCategory());
        dto.setTitle(complaint.getTitle());
        dto.setDescription(complaint.getDescription());
        dto.setPreferredContactMethod(complaint.getContactPreference());
        dto.setStatus(complaint.getStatus());
        
        if (complaint.getExpectedResolutionDate() != null) {
            dto.setExpectedResolutionDate(complaint.getExpectedResolutionDate().atStartOfDay());
        }
        
        dto.setResolutionNotes(complaint.getResolutionNotes());
        dto.setCreatedAt(complaint.getCreatedAt());
        dto.setActionHistory(Collections.emptyList()); // Temporarily empty to isolate loading issue

        return dto;
    }
}
