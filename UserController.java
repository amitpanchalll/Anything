package com.hotel.booking.controller;

import com.hotel.booking.payload.ApiResponse;
import com.hotel.booking.payload.RegisterRequest;
import com.hotel.booking.payload.UpdateProfileRequest;
import com.hotel.booking.payload.UserDto;
import com.hotel.booking.payload.UserStatusUpdateRequest;
import com.hotel.booking.service.AuthService;
import com.hotel.booking.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuthService authService;

    public UserController(UserService userService, AuthService authService) {
        this.userService = userService;
        this.authService = authService;
    }

    // US003, US013: Get Profile
    @GetMapping("/profile")
    public ResponseEntity<UserDto> getProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDto userDto = userService.getUserProfile(authentication.getName());
        return ResponseEntity.ok(userDto);
    }

    // US013: Update Profile
    @PutMapping("/profile")
    public ResponseEntity<ApiResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest updateRequest) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        UserDto updatedUser = userService.updateProfile(authentication.getName(), updateRequest);
        return ResponseEntity.ok(new ApiResponse(true, "Your profile has been updated successfully.", updatedUser));
    }

    // US019: View all users (Admin)
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<UserDto>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir
    ) {
        return ResponseEntity.ok(userService.getAllUsers(page, size, sortBy, sortDir));
    }

    // US019: Admin creating other Admins/Staff
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping
    public ResponseEntity<ApiResponse> createUser(@Valid @RequestBody RegisterRequest registerRequest) {
        String responseMessage = authService.registerStaffOrAdmin(registerRequest);
        return new ResponseEntity<>(new ApiResponse(true, "User account created successfully. " + responseMessage), HttpStatus.CREATED);
    }

    // US019: Update User Status (Activate/Deactivate)
    @PreAuthorize("hasRole('ADMIN')")
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse> updateUserStatus(@PathVariable Long id, @RequestBody UserStatusUpdateRequest request) {
        UserDto updatedUser = userService.updateUserStatus(id, request.isActive());
        String statusText = request.isActive() ? "activated" : "deactivated";
        return ResponseEntity.ok(new ApiResponse(true, "User successfully " + statusText, updatedUser));
    }
}
