package com.hotel.booking.payload;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterRequest {

    @NotBlank(message = "Name is required")
    @Size(min = 2, message = "Name must be at least 2 characters long.")
    @Pattern(regexp = "^[a-zA-Z\\s.-]+$", message = "Name must contain only letters, spaces, dots, or hyphens.")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address.")
    private String email;

    @NotBlank(message = "Mobile number is required")
    @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "Enter a valid mobile number.")
    private String mobileNumber;

    @NotBlank(message = "Address is required")
    @Size(min = 5, message = "Address must be at least 5 characters long.")
    private String address;

    @NotBlank(message = "Username is required")
    @Size(min = 5, message = "Username must be at least 5 characters and unique.")
    @Pattern(regexp = "^\\S+$", message = "Username must be at least 5 characters and unique.") // No spaces
    private String username;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must be at least 8 characters and include a mix of uppercase, lowercase, number, and special character.")
    @Pattern(regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>\\/?]).{8,}$", message = "Password must be at least 8 characters and include a mix of uppercase, lowercase, number, and special character.")
    private String password;

    @NotBlank(message = "Confirm Password is required")
    private String confirmPassword;
    
    // For admin creating other admins/staff (US019)
    private String selectedRole; 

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

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(String confirmPassword) {
        this.confirmPassword = confirmPassword;
    }

    public String getSelectedRole() {
        return selectedRole;
    }

    public void setSelectedRole(String selectedRole) {
        this.selectedRole = selectedRole;
    }
}
