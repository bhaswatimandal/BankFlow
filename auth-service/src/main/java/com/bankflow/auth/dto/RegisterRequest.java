package com.bankflow.auth.dto;

import com.bankflow.auth.utils.AuthConstants;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    @Size(max = AuthConstants.MAX_EMAIL_LENGTH,
            message = "Email cannot exceed 254 characters")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = AuthConstants.MIN_PASSWORD_LENGTH,
            max = AuthConstants.MAX_PASSWORD_LENGTH,
            message = "Password must be between 12 and 72 characters")
    private String password;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}