package com.hotel.booking.service.impl;

import com.hotel.booking.entity.*;
import com.hotel.booking.exception.BadRequestException;
import com.hotel.booking.exception.ResourceNotFoundException;
import com.hotel.booking.payload.BookingDto;
import com.hotel.booking.payload.BookingRequest;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.RoomRepository;
import com.hotel.booking.repository.UserRepository;
import com.hotel.booking.service.BookingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;

    public BookingServiceImpl(BookingRepository bookingRepository, UserRepository userRepository, RoomRepository roomRepository) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public BookingDto createBooking(String username, BookingRequest bookingRequest) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Room room = roomRepository.findById(bookingRequest.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        // Validation (US005)
        if (!bookingRequest.getCheckOutDate().isAfter(bookingRequest.getCheckInDate())) {
            throw new BadRequestException("Check-out date must be after check-in date.");
        }

        int totalGuests = bookingRequest.getAdults() + bookingRequest.getChildren();
        if (totalGuests > room.getMaxOccupancy()) {
            throw new BadRequestException("Number of guests exceeds the maximum occupancy of the room.");
        }

        List<Booking> overlappingBookings = bookingRepository.findOverlappingBookings(
                room.getId(), bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());

        if (!overlappingBookings.isEmpty()) {
            throw new BadRequestException("The selected room is not available for the requested dates.");
        }

        long numberOfNights = ChronoUnit.DAYS.between(bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());
        BigDecimal totalAmount = room.getPricePerNight().multiply(BigDecimal.valueOf(numberOfNights));

        Booking booking = new Booking();
        booking.setCustomer(user);
        booking.setRoom(room);
        booking.setCheckInDate(bookingRequest.getCheckInDate());
        booking.setCheckOutDate(bookingRequest.getCheckOutDate());
        booking.setNumberOfAdults(bookingRequest.getAdults());
        booking.setNumberOfChildren(bookingRequest.getChildren());
        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setTotalAmount(totalAmount);
        booking.setSpecialRequests(bookingRequest.getSpecialRequests());

        Booking savedBooking = bookingRepository.save(booking);

        return mapToDto(savedBooking);
    }

    @Override
    public Page<BookingDto> getCustomerBookings(String username, int page, int size, String sortBy, String sortDir) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Booking> bookings = bookingRepository.findByCustomerId(user.getId(), pageable);

        return bookings.map(this::mapToDto);
    }

    @Override
    public BookingDto cancelBooking(String username, Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getCustomer().getUsername().equals(username)) {
            throw new BadRequestException("You are not authorized to cancel this booking.");
        }

        if (booking.getStatus() == BookingStatus.CANCELED) {
             throw new BadRequestException("Booking is already canceled.");
        }
        
        if (booking.getStatus() == BookingStatus.CHECKED_IN || booking.getStatus() == BookingStatus.CHECKED_OUT) {
             throw new BadRequestException("Cannot cancel a booking that is active or completed.");
        }

        booking.setStatus(BookingStatus.CANCELED);
        Booking updatedBooking = bookingRepository.save(booking);

        return mapToDto(updatedBooking);
    }

    @Override
    public BookingDto updateBooking(String username, Long bookingId, BookingRequest bookingRequest) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));

        if (!booking.getCustomer().getUsername().equals(username)) {
            throw new BadRequestException("You are not authorized to update this booking.");
        }

        if (booking.getStatus() == BookingStatus.CANCELED || booking.getStatus() == BookingStatus.CHECKED_IN || booking.getStatus() == BookingStatus.CHECKED_OUT) {
             throw new BadRequestException("Cannot update a booking that is canceled, active, or completed.");
        }

        Room newRoom = roomRepository.findById(bookingRequest.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        if (!bookingRequest.getCheckOutDate().isAfter(bookingRequest.getCheckInDate())) {
            throw new BadRequestException("Check-out date must be after check-in date.");
        }

        int totalGuests = bookingRequest.getAdults() + bookingRequest.getChildren();
        if (totalGuests > newRoom.getMaxOccupancy()) {
            throw new BadRequestException("Number of guests exceeds the maximum occupancy of the room.");
        }

        // Check for overlapping bookings, excluding THIS booking
        List<Booking> overlappingBookings = bookingRepository.findOverlappingBookings(
                newRoom.getId(), bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());

        boolean isRoomAvailable = overlappingBookings.isEmpty() || 
            (overlappingBookings.size() == 1 && overlappingBookings.get(0).getId().equals(booking.getId()));

        if (!isRoomAvailable) {
            throw new BadRequestException("The selected room is not available for the requested dates.");
        }

        // Update details
        long numberOfNights = ChronoUnit.DAYS.between(bookingRequest.getCheckInDate(), bookingRequest.getCheckOutDate());
        BigDecimal totalAmount = newRoom.getPricePerNight().multiply(BigDecimal.valueOf(numberOfNights));

        booking.setRoom(newRoom);
        booking.setCheckInDate(bookingRequest.getCheckInDate());
        booking.setCheckOutDate(bookingRequest.getCheckOutDate());
        booking.setNumberOfAdults(bookingRequest.getAdults());
        booking.setNumberOfChildren(bookingRequest.getChildren());
        booking.setTotalAmount(totalAmount);
        booking.setSpecialRequests(bookingRequest.getSpecialRequests());

        Booking updatedBooking = bookingRepository.save(booking);

        return mapToDto(updatedBooking);
    }

    @Override
    public Page<BookingDto> getAllBookings(String search, BookingStatus status, java.time.LocalDate startDate, java.time.LocalDate endDate, int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        
        Page<Booking> bookings = bookingRepository.searchBookings(
            (search != null && !search.trim().isEmpty()) ? search.trim() : null,
            status,
            startDate,
            endDate,
            pageable
        );

        return bookings.map(this::mapToDto);
    }


    @Override
    public BookingDto updateBookingStatus(Long bookingId, BookingStatus status) {
         Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
                
         Room room = booking.getRoom();
                
         // Simple State Machine validation
         if (status == BookingStatus.CHECKED_IN) {
             // Mark room as occupied
             room.setStatus(RoomStatus.OCCUPIED);
             roomRepository.save(room);
         } else if (status == BookingStatus.CHECKED_OUT || status == BookingStatus.CANCELED) {
             // Free up the room, unless it's under maintenance
             if (room.getStatus() != RoomStatus.UNDER_MAINTENANCE) {
                 room.setStatus(RoomStatus.AVAILABLE);
                 roomRepository.save(room);
             }
         }
         
         booking.setStatus(status);
         Booking updatedBooking = bookingRepository.save(booking);
         
         return mapToDto(updatedBooking);
    }
    
    @Override
    public BookingDto getBookingById(Long id) {
        Booking booking = bookingRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
        return mapToDto(booking);
    }

    private BookingDto mapToDto(Booking booking) {
        BookingDto dto = new BookingDto();
        dto.setId(booking.getId());
        dto.setCustomerId(booking.getCustomer().getId());
        dto.setRoomId(booking.getRoom().getId());
        dto.setCheckInDate(booking.getCheckInDate());
        dto.setCheckOutDate(booking.getCheckOutDate());
        dto.setAdults(booking.getNumberOfAdults());
        dto.setChildren(booking.getNumberOfChildren());
        dto.setStatus(booking.getStatus());
        dto.setTotalAmount(booking.getTotalAmount());
        dto.setSpecialRequests(booking.getSpecialRequests());
        dto.setRoomNumber(booking.getRoom().getRoomNumber());
        return dto;
    }
}
