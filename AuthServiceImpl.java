package com.hotel.booking.service.impl;

import com.hotel.booking.entity.Role;
import com.hotel.booking.entity.User;
import com.hotel.booking.exception.BadRequestException;
import com.hotel.booking.payload.JwtAuthResponse;
import com.hotel.booking.payload.LoginRequest;
import com.hotel.booking.payload.RegisterRequest;
import com.hotel.booking.payload.UserDto;
import com.hotel.booking.repository.UserRepository;
import com.hotel.booking.security.JwtTokenProvider;
import com.hotel.booking.service.AuthService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    private static final int MAX_FAILED_ATTEMPTS = 3;

    public AuthServiceImpl(AuthenticationManager authenticationManager,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           JwtTokenProvider jwtTokenProvider) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public String register(RegisterRequest registerRequest) {
        return registerUserWithRole(registerRequest, Role.ROLE_CUSTOMER);
    }
    
    @Override
    public String registerStaffOrAdmin(RegisterRequest registerRequest) {
        Role roleToAssign = Role.ROLE_STAFF;
        if(registerRequest.getSelectedRole() != null && registerRequest.getSelectedRole().equalsIgnoreCase("ADMIN")){
            roleToAssign = Role.ROLE_ADMIN;
        }
        return registerUserWithRole(registerRequest, roleToAssign);
    }

    @Transactional
    private String registerUserWithRole(RegisterRequest registerRequest, Role role) {
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new BadRequestException("Username must be at least 5 characters and unique.");
        }
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new BadRequestException("Email already registered");
        }
        if (userRepository.existsByMobileNumber(registerRequest.getMobileNumber())) {
            throw new BadRequestException("Mobile number already registered.");
        }
        if (!registerRequest.getPassword().equals(registerRequest.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match.");
        }

        User user = new User();
        user.setName(registerRequest.getName());
        user.setUsername(registerRequest.getUsername());
        user.setEmail(registerRequest.getEmail());
        user.setMobileNumber(registerRequest.getMobileNumber());
        user.setAddress(registerRequest.getAddress());
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        user.setRole(role);
        user.setActive(true); // Ensure new users are active by default

        userRepository.save(user);

        return "User registered successfully! User ID: " + user.getId();
    }

    @Override
    @Transactional
    public JwtAuthResponse login(LoginRequest loginRequest) {
        // 1. Fetch user first to check state
        User user = userRepository.findByUsername(loginRequest.getUsername())
                .orElseThrow(() -> new BadRequestException("Invalid username or password."));
                
        if (user.isLocked()) {
            throw new BadRequestException("Your account is locked. Please contact support.");
        }
        
        if (!user.isActive()) {
            throw new BadRequestException("Your account is inactive. Please contact support.");
        }

        try {
            // 2. Perform authentication
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);

            // 3. Reset attempts on success
            if (user.getFailedLoginAttempts() > 0) {
                user.setFailedLoginAttempts(0);
                userRepository.save(user);
            }

            String token = jwtTokenProvider.generateToken(authentication);

            UserDto userDto = new UserDto(
                    user.getId(), user.getName(), user.getEmail(),
                    user.getUsername(), user.getMobileNumber(), user.getAddress(), user.getRole()
            );

            return new JwtAuthResponse(token, userDto);

        } catch (BadCredentialsException ex) {
            // 4. Update failed attempts and stop
            int attempts = user.getFailedLoginAttempts() + 1;
            user.setFailedLoginAttempts(attempts);
            
            if (attempts >= MAX_FAILED_ATTEMPTS) {
                user.setLocked(true);
            }
            userRepository.save(user);
            throw new BadRequestException("Invalid username or password.");
        } catch (LockedException ex) {
            throw new BadRequestException("Your account is locked. Please contact support.");
        }
    }
}