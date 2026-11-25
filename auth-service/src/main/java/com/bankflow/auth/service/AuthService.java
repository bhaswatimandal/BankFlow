package com.bankflow.auth.service;

import java.util.List;
import java.util.UUID;

import com.bankflow.auth.dto.AdminCustomerResponse;
import com.bankflow.auth.dto.AuthResponse;
import com.bankflow.auth.dto.AuthResult;
import com.bankflow.auth.dto.CustomerLookupResponse;
import com.bankflow.auth.dto.LoginRequest;
import com.bankflow.auth.dto.RegisterRequest;
import com.bankflow.auth.dto.RegisterResponse;

public interface AuthService {

    RegisterResponse register(RegisterRequest request);

    AuthResult login(LoginRequest request);
    
    long getTotalCustomerCount();
    
    CustomerLookupResponse getCustomerById(UUID customerId);
    List<AdminCustomerResponse> getAllCustomers();
    
    AuthResult refresh(String refreshToken);
}