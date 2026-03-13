package com.hotel.booking.service.impl;

import com.hotel.booking.entity.Booking;
import com.hotel.booking.entity.Room;
import com.hotel.booking.entity.RoomStatus;
import com.hotel.booking.entity.RoomType;
import com.hotel.booking.exception.BadRequestException;
import com.hotel.booking.exception.ResourceNotFoundException;
import com.hotel.booking.payload.RoomDto;
import com.hotel.booking.payload.RoomRequest;
import com.hotel.booking.repository.BookingRepository;
import com.hotel.booking.repository.RoomRepository;
import com.hotel.booking.service.RoomService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public RoomServiceImpl(RoomRepository roomRepository, BookingRepository bookingRepository) {
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    public RoomDto addRoom(RoomRequest roomRequest) {
        if (roomRepository.existsByRoomNumber(roomRequest.getRoomNumber())) {
            throw new BadRequestException("Room Number is required and must be unique.");
        }

        Room room = new Room();
        room.setRoomNumber(roomRequest.getRoomNumber());
        room.setRoomType(roomRequest.getRoomType());
        room.setPricePerNight(roomRequest.getPricePerNight());
        room.setAmenities(roomRequest.getAmenities());
        room.setStatus(roomRequest.getStatus());
        room.setMaxOccupancy(roomRequest.getMaxOccupancy());
        room.setDescription(roomRequest.getDescription());

        Room newRoom = roomRepository.save(room);
        return mapToDto(newRoom);
    }

    @Override
    public RoomDto updateRoom(Long roomId, RoomRequest roomRequest) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        // Rooms marked as 'Occupied' cannot be updated (US015)
        if (room.getStatus() == RoomStatus.OCCUPIED) {
            throw new BadRequestException("Rooms marked as 'Occupied' cannot be updated.");
        }
        
        // System checks for active or upcoming reservations (US015)
        // A simple check: if it's currently booked in the future
        LocalDate today = LocalDate.now();
        List<Booking> upcomingBookings = bookingRepository.findOverlappingBookings(roomId, today, today.plusYears(100));
        if (!upcomingBookings.isEmpty()) {
            throw new BadRequestException("Room has active or upcoming reservations. Updation is blocked.");
        }

        room.setRoomType(roomRequest.getRoomType());
        room.setPricePerNight(roomRequest.getPricePerNight());
        room.setAmenities(roomRequest.getAmenities());
        room.setStatus(roomRequest.getStatus());
        room.setMaxOccupancy(roomRequest.getMaxOccupancy());
        room.setDescription(roomRequest.getDescription());
        
        Room updatedRoom = roomRepository.save(room);
        return mapToDto(updatedRoom);
    }

    @Override
    public void deleteRoom(Long roomId) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));

        LocalDate today = LocalDate.now();
        List<Booking> upcomingBookings = bookingRepository.findOverlappingBookings(roomId, today, today.plusYears(100));
        if (!upcomingBookings.isEmpty()) {
            throw new BadRequestException("Room has active or upcoming reservations. Deletion is blocked.");
        }

        try {
            roomRepository.delete(room);
        } catch (Exception e) {
            throw new BadRequestException("Cannot delete room due to existing historical records. Please change its status to Maintenance instead.");
        }
    }

    @Override
    public Page<RoomDto> getAvailableRooms(int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Room> rooms = roomRepository.findByStatus(RoomStatus.AVAILABLE, pageable);
        return rooms.map(this::mapToDto);
    }

    @Override
    public Page<RoomDto> getAllRooms(String search, RoomType type, int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<Room> rooms;
        
        if (search != null && !search.trim().isEmpty()) {
            // US015 Search functionality
            rooms = roomRepository.findByRoomNumberContainingIgnoreCaseOrRoomType(search, type, pageable);
        } else {
            rooms = roomRepository.findAll(pageable);
        }
        
        return rooms.map(this::mapToDto);
    }

    @Override
    public Page<RoomDto> searchAvailableRooms(LocalDate checkInDate, LocalDate checkOutDate, 
                                              int adults, int children, RoomType roomType, 
                                              int page, int size, String sortBy, String sortDir) {
        // Validation (US004)
        if(checkInDate == null || checkOutDate == null) {
            throw new BadRequestException("Check-in and Check-out dates are required.");
        }
        if (checkInDate.isBefore(LocalDate.now())) {
            throw new BadRequestException("Check-in date cannot be in the past.");
        }
        if (!checkOutDate.isAfter(checkInDate)) {
            throw new BadRequestException("Check-out date must be after the check-in date.");
        }
        if (adults < 1) {
            throw new BadRequestException("At least one adult must be selected.");
        }
        if (children < 0) {
            throw new BadRequestException("Number of children cannot be negative.");
        }
        if (roomType == null) {
            throw new BadRequestException("Please select a room type.");
        }

        int totalGuests = adults + children;

        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        
        // Fetch all rooms of this type
        Page<Room> allRoomsOfType = roomRepository.findAll(pageable); // Need a proper custom query, let's filter manually for simplicity given it's a small app
        
        // Let's implement the logic: 
        // 1. Must be of right type
        // 2. Must not exceed occupancy
        // 3. Must not have overlapping bookings
        // 4. Must not be Under Maintenance or Not Available
        
        List<RoomDto> availableRooms = roomRepository.findAll().stream()
                .filter(r -> r.getRoomType() == roomType)
                .filter(r -> r.getMaxOccupancy() >= totalGuests)
                .filter(r -> r.getStatus() == RoomStatus.AVAILABLE || r.getStatus() == RoomStatus.OCCUPIED) 
                // Occupied today is fine if the new booking is next month. 
                .filter(r -> {
                    List<Booking> overlapping = bookingRepository.findOverlappingBookings(r.getId(), checkInDate, checkOutDate);
                    return overlapping.isEmpty();
                })
                .map(this::mapToDto)
                .collect(Collectors.toList());
                
        // For simplicity we return the list as a Page implies converting it back. 
        // In a real prod this must be handled by JPA criteria query.
        
        // We'll throw if none exist per US004
        if (availableRooms.isEmpty()) {
             throw new ResourceNotFoundException("No rooms available for the selected dates. Please try different dates.");
        }
        
        // Creating a simple PageImpl for the response
        return new org.springframework.data.domain.PageImpl<>(availableRooms, pageable, availableRooms.size());
    }

    @Override
    public RoomDto getRoomById(Long id) {
        Room room = roomRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        return mapToDto(room);
    }

    private RoomDto mapToDto(Room room) {
        return new RoomDto(
                room.getId(),
                room.getRoomNumber(),
                room.getRoomType(),
                room.getPricePerNight(),
                room.getAmenities(),
                room.getStatus(),
                room.getMaxOccupancy(),
                room.getDescription()
        );
    }
}
