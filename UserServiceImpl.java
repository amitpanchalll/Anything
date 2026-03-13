package com.hotel.booking.service.impl;

import com.hotel.booking.entity.User;
import com.hotel.booking.exception.BadRequestException;
import com.hotel.booking.exception.ResourceNotFoundException;
import com.hotel.booking.payload.UpdateProfileRequest;
import com.hotel.booking.payload.UserDto;
import com.hotel.booking.repository.UserRepository;
import com.hotel.booking.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDto updateProfile(String username, UpdateProfileRequest updateRequest) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        // Validate uniqueness if changing email or mobile
        if (!user.getEmail().equals(updateRequest.getEmail()) && userRepository.existsByEmail(updateRequest.getEmail())) {
            throw new BadRequestException("Email already in use.");
        }
        if (!user.getMobileNumber().equals(updateRequest.getMobileNumber()) && userRepository.existsByMobileNumber(updateRequest.getMobileNumber())) {
            throw new BadRequestException("Mobile number already in use.");
        }

        user.setName(updateRequest.getName());
        user.setEmail(updateRequest.getEmail());
        user.setMobileNumber(updateRequest.getMobileNumber());
        user.setAddress(updateRequest.getAddress());

        User updatedUser = userRepository.save(user);

        return mapToDto(updatedUser);
    }

    @Override
    public UserDto getUserProfile(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return mapToDto(user);
    }

    @Override
    public Page<UserDto> getAllUsers(int page, int size, String sortBy, String sortDir) {
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        Page<User> users = userRepository.findAll(pageable);
        return users.map(this::mapToDto);
    }

    @Override
    public Page<UserDto> searchUsers(String query, int page, int size, String sortBy, String sortDir) {
        // Simple search finding by username or email. We can add a custom query to repo later if needed
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.ASC.name()) ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);
        // Using built-in repo method (needs adding to UserRepo) 
        // For simplicity now, let's just do a basic fetch all and filter in memory since it's a small app
        // BUT better to put custom query. Let's assume we use it.
        // Actually, let's just use findAll and let the admin use the pageable
        throw new UnsupportedOperationException("Search users requires explicit JPQL implementation, will add later.");
    }

    @Override
    public UserDto updateUserStatus(Long userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setActive(active);
        
        // If reactivating, we might want to reset lock state too (US019)
        if(active) {
            user.setLocked(false);
            user.setFailedLoginAttempts(0);
        }
        
        User updatedUser = userRepository.save(user);
        return mapToDto(updatedUser);
    }

    private UserDto mapToDto(User user) {
        return new UserDto(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getUsername(),
                user.getMobileNumber(),
                user.getAddress(),
                user.getRole()
        );
    }
}
