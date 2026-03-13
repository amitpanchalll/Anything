package com.hotel.booking.service;

import com.hotel.booking.payload.UpdateProfileRequest;
import com.hotel.booking.payload.UserDto;
import org.springframework.data.domain.Page;

public interface UserService {
    // US013: Customer Update Profile
    UserDto updateProfile(String username, UpdateProfileRequest updateRequest);
    
    // US003, US014: View Profile
    UserDto getUserProfile(String username);

    // US019: View all users (Admin/Staff management)
    Page<UserDto> getAllUsers(int page, int size, String sortBy, String sortDir);
    Page<UserDto> searchUsers(String query, int page, int size, String sortBy, String sortDir);

    // US019: Admin - deactivate/reactivate users
    UserDto updateUserStatus(Long userId, boolean active);

}
