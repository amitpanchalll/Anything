package com.hotel.booking.repository;

import com.hotel.booking.entity.Booking;
import com.hotel.booking.entity.User;
import com.hotel.booking.entity.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByCustomerOrderByCreatedAtDesc(User customer);

    Page<Booking> findByCustomer(User customer, Pageable pageable);
    Page<Booking> findByCustomerId(Long customerId, Pageable pageable);

    @Query("SELECT b FROM Booking b WHERE b.room.id = :roomId AND b.status != 'CANCELED' " +
           "AND ((b.checkInDate <= :checkOutDate) AND (b.checkOutDate >= :checkInDate))")
    List<Booking> findOverlappingBookings(@Param("roomId") Long roomId, 
                                          @Param("checkInDate") LocalDate checkInDate, 
                                          @Param("checkOutDate") LocalDate checkOutDate);

    Page<Booking> findByStatus(BookingStatus status, Pageable pageable);

    @Query("SELECT b FROM Booking b WHERE " +
           "(:status IS NULL OR b.status = :status) AND " +
           "(:startDate IS NULL OR b.checkInDate >= :startDate) AND " +
           "(:endDate IS NULL OR b.checkInDate <= :endDate) AND " +
           "(:search IS NULL OR " +
           "CAST(b.id AS string) LIKE %:search% OR " +
           "LOWER(b.customer.name) LIKE LOWER(CONCAT('%', :search%, '%')) OR " +
           "LOWER(b.customer.username) LIKE LOWER(CONCAT('%', :search%, '%')))")
    Page<Booking> searchBookings(@Param("search") String search, 
                                 @Param("status") BookingStatus status, 
                                 @Param("startDate") LocalDate startDate,
                                 @Param("endDate") LocalDate endDate,
                                 Pageable pageable);
}
