package com.hotel.booking.service;

import com.hotel.booking.payload.LoginRequest;
import com.hotel.booking.payload.RegisterRequest;
import com.hotel.booking.payload.JwtAuthResponse;

public interface AuthService {
    String register(RegisterRequest registerRequest);
    
    // Admin creates staff/admin
    String registerStaffOrAdmin(RegisterRequest registerRequest);
    
    JwtAuthResponse login(LoginRequest loginRequest);
}
