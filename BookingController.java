package com.hotel.booking.controller;

import com.hotel.booking.entity.BookingStatus;
import com.hotel.booking.payload.ApiResponse;
import com.hotel.booking.payload.BookingDto;
import com.hotel.booking.payload.BookingRequest;
import com.hotel.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // US005: Create Booking (Customer only)
    @PreAuthorize("hasRole('CUSTOMER')")
    @PostMapping
    public ResponseEntity<ApiResponse> createBooking(@Valid @RequestBody BookingRequest bookingRequest) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        BookingDto bookingDto = bookingService.createBooking(authentication.getName(), bookingRequest);
        return new ResponseEntity<>(new ApiResponse(true, "Booking successful.", bookingDto), HttpStatus.CREATED);
    }

    // US009, US010: Get Customer Bookings
    @PreAuthorize("hasRole('CUSTOMER')")
    @GetMapping("/my-bookings")
    public ResponseEntity<Page<BookingDto>> getMyBookings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "checkInDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return ResponseEntity.ok(bookingService.getCustomerBookings(authentication.getName(), page, size, sortBy, sortDir));
    }

    // US009: Update Reservation (Customer)
    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/{bookingId}")
    public ResponseEntity<ApiResponse> updateBooking(@PathVariable Long bookingId, @Valid @RequestBody BookingRequest bookingRequest) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        BookingDto bookingDto = bookingService.updateBooking(authentication.getName(), bookingId, bookingRequest);
        return ResponseEntity.ok(new ApiResponse(true, "Booking updated successfully.", bookingDto));
    }

    // US008: Cancel Booking
    @PreAuthorize("hasRole('CUSTOMER')")
    @PutMapping("/{bookingId}/cancel")
    public ResponseEntity<ApiResponse> cancelBooking(@PathVariable Long bookingId) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        BookingDto bookingDto = bookingService.cancelBooking(authentication.getName(), bookingId);
        return ResponseEntity.ok(new ApiResponse(true, "Booking cancelled successfully.", bookingDto));
    }

    // US017, US018: Get All Bookings (Admin only)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<BookingDto>> getAllBookings(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "checkInDate") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir
    ) {
        return ResponseEntity.ok(bookingService.getAllBookings(search, status, startDate, endDate, page, size, sortBy, sortDir));
    }

    // US017: Update Booking Status (Admin)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{bookingId}/status")
    public ResponseEntity<ApiResponse> updateBookingStatus(
            @PathVariable Long bookingId,
            @RequestParam BookingStatus status
    ) {
        BookingDto bookingDto = bookingService.updateBookingStatus(bookingId, status);
        return ResponseEntity.ok(new ApiResponse(true, "Booking status updated successfully.", bookingDto));
    }
}
