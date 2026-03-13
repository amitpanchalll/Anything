package com.hotel.booking.service;

import com.hotel.booking.entity.RoomType;
import com.hotel.booking.payload.RoomDto;
import com.hotel.booking.payload.RoomRequest;
import org.springframework.data.domain.Page;

import java.time.LocalDate;

public interface RoomService {
    
    // US016: Add Room
    RoomDto addRoom(RoomRequest roomRequest);
    
    // US015: Edit Room
    RoomDto updateRoom(Long roomId, RoomRequest roomRequest);
    
    // US015: Delete Room
    void deleteRoom(Long roomId);
    
    // US015: List/Search rooms for Admin
    Page<RoomDto> getAllRooms(String search, RoomType type, int page, int size, String sortBy, String sortDir);
    
    // US004: List all available rooms (for exploration)
    Page<RoomDto> getAvailableRooms(int page, int size, String sortBy, String sortDir);

    // US004: Search Available Rooms (Customer)
    Page<RoomDto> searchAvailableRooms(LocalDate checkInDate, LocalDate checkOutDate, 
                                       int adults, int children, RoomType roomType, 
                                       int page, int size, String sortBy, String sortDir);
                                       
    RoomDto getRoomById(Long id);
}
