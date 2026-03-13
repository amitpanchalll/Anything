package com.hotel.booking.controller;

import com.hotel.booking.entity.RoomType;
import com.hotel.booking.payload.ApiResponse;
import com.hotel.booking.payload.RoomDto;
import com.hotel.booking.payload.RoomRequest;
import com.hotel.booking.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    // US016: Add Room (Admin only)
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse> addRoom(@Valid @RequestBody RoomRequest roomRequest) {
        RoomDto roomDto = roomService.addRoom(roomRequest);
        return new ResponseEntity<>(new ApiResponse(true, "Room details added successfully.", roomDto), HttpStatus.CREATED);
    }

    // US015: Edit Room (Admin only)
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{roomId}")
    public ResponseEntity<ApiResponse> updateRoom(@PathVariable Long roomId, @Valid @RequestBody RoomRequest roomRequest) {
        RoomDto roomDto = roomService.updateRoom(roomId, roomRequest);
        return ResponseEntity.ok(new ApiResponse(true, "Room details updated successfully.", roomDto));
    }

    // US015: Delete Room (Admin only)
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{roomId}")
    public ResponseEntity<ApiResponse> deleteRoom(@PathVariable Long roomId) {
        roomService.deleteRoom(roomId);
        return ResponseEntity.ok(new ApiResponse(true, "Room deleted successfully."));
    }

    // US015: List & Search all rooms (Admin only)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/admin")
    public ResponseEntity<Page<RoomDto>> getAllRooms(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) RoomType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "roomNumber") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(roomService.getAllRooms(search, type, page, size, sortBy, sortDir));
    }

    // Public explore endpoint
    @GetMapping
    public ResponseEntity<Page<RoomDto>> getAvailableRooms(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(roomService.getAvailableRooms(page, size, sortBy, sortDir));
    }

    // US004: Search Available Rooms (Customer - also open to public for landing page)
    @GetMapping("/search")
    public ResponseEntity<Page<RoomDto>> searchAvailableRooms(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkInDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate checkOutDate,
            @RequestParam(defaultValue = "1") int adults,
            @RequestParam(defaultValue = "0") int children,
            @RequestParam RoomType roomType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "pricePerNight") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(roomService.searchAvailableRooms(
                checkInDate, checkOutDate, adults, children, roomType, page, size, sortBy, sortDir
        ));
    }
    
    // Get single room details
    @GetMapping("/{id}")
    public ResponseEntity<RoomDto> getRoomById(@PathVariable Long id) {
        return ResponseEntity.ok(roomService.getRoomById(id));
    }
}
