package com.hotel.booking.service;

import com.hotel.booking.entity.BookingStatus;
import com.hotel.booking.payload.BookingDto;
import com.hotel.booking.payload.BookingRequest;
import org.springframework.data.domain.Page;

import java.util.List;

public interface BookingService {

    // US005: Make a booking
    BookingDto createBooking(String username, BookingRequest bookingRequest);

    // US009, US010: View booking history (Customer)
    Page<BookingDto> getCustomerBookings(String username, int page, int size, String sortBy, String sortDir);

    // US008: Cancel booking
    BookingDto cancelBooking(String username, Long bookingId);

    // US017, US018: View, Search, Filter all bookings
    Page<BookingDto> getAllBookings(String search, BookingStatus status, java.time.LocalDate startDate, java.time.LocalDate endDate, int page, int size, String sortBy, String sortDir);

    // US017: Update booking status (Admin) - e.g. Check-in, Check-out
    BookingDto updateBookingStatus(Long bookingId, BookingStatus status);
    
    // US009: Update Reservation (Customer)
    BookingDto updateBooking(String username, Long bookingId, BookingRequest bookingRequest);
    
    // For internal use
    BookingDto getBookingById(Long id);
}
