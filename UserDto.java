package com.hotel.booking.payload;

import com.hotel.booking.entity.Role;

public class UserDto {
    private Long id;
    private String name;
    private String email;
    private String username;
    private String mobileNumber;
    private String address;
    private Role role;
    
    public UserDto(Long id, String name, String email, String username, String mobileNumber, String address, Role role) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.username = username;
        this.mobileNumber = mobileNumber;
        this.address = address;
        this.role = role;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
