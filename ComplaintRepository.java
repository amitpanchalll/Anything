package com.hotel.booking.repository;

import com.hotel.booking.entity.Complaint;
import com.hotel.booking.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    Page<Complaint> findByCustomer(User customer, Pageable pageable);

    Optional<Complaint> findByComplaintReference(String complaintReference);

    Page<Complaint> findByAssignedStaff(User staff, Pageable pageable);
}
