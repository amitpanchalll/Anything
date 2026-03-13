package com.hotel.booking.controller;

import com.hotel.booking.payload.ApiResponse;
import com.hotel.booking.payload.JwtAuthResponse;
import com.hotel.booking.payload.LoginRequest;
import com.hotel.booking.payload.RegisterRequest;
import com.hotel.booking.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // US001: Customer Registration
    @PostMapping("/register/customer")
    public ResponseEntity<ApiResponse> register(@Valid @RequestBody RegisterRequest registerRequest) {
        String responseMessage = authService.register(registerRequest);
        return new ResponseEntity<>(new ApiResponse(true, responseMessage), HttpStatus.CREATED);
    }

    // US002: Login
    @PostMapping("/login")
    public ResponseEntity<ApiResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        JwtAuthResponse authResponse = authService.login(loginRequest);
        return ResponseEntity.ok(new ApiResponse(true, "Login successful", authResponse));
    }
}
