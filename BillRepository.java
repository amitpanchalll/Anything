package com.hotel.booking.repository;

import com.hotel.booking.entity.Bill;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BillRepository extends JpaRepository<Bill, Long> {
    Optional<Bill> findByBookingId(Long bookingId);
    Page<Bill> findByCustomerUsername(String username, Pageable pageable);
    
    // US020: Search by customer username or ID and filter by status with prioritization
    // Matches come first, rest follow
    @org.springframework.data.jpa.repository.Query("SELECT b FROM Bill b " +
            "ORDER BY " +
            "(CASE WHEN :search IS NOT NULL AND (LOWER(b.customer.username) LIKE LOWER(CONCAT('%', :search, '%')) OR str(b.id) LIKE CONCAT('%', :search, '%')) THEN 0 ELSE 1 END) ASC, " +
            "(CASE WHEN :status IS NOT NULL AND b.paymentStatus = :status THEN 0 ELSE 1 END) ASC, " +
            "b.dateOfIssue DESC")
    Page<Bill> findAllWithPriority(String search, com.hotel.booking.entity.PaymentStatus status, Pageable pageable);
    
    // Hard filter version (in case needed)
    @org.springframework.data.jpa.repository.Query("SELECT b FROM Bill b WHERE " +
            "(:search IS NULL OR LOWER(b.customer.username) LIKE LOWER(CONCAT('%', :search, '%')) OR str(b.id) LIKE CONCAT('%', :search, '%')) AND " +
            "(:status IS NULL OR b.paymentStatus = :status)")
    Page<Bill> findAllBySearchAndStatus(String search, com.hotel.booking.entity.PaymentStatus status, Pageable pageable);
}
