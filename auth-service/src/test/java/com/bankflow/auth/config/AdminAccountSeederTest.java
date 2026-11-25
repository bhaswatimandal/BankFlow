
package com.bankflow.auth.config;

import com.bankflow.auth.entity.AuthUser;
import com.bankflow.auth.repository.AuthUserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAccountSeederTest {

    @Mock
    private AuthUserRepository authUserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AdminAccountSeeder adminAccountSeeder;

    @Test
    void shouldCreateInternalAccountsWhenTheyDoNotExist() throws Exception {

        when(authUserRepository.findByEmailIgnoreCase(any()))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode(anyString()))
                .thenReturn("encoded-password");

        CommandLineRunner runner = adminAccountSeeder.createInternalAccounts(
                authUserRepository, passwordEncoder);

        runner.run();

        ArgumentCaptor<AuthUser> userCaptor =
                ArgumentCaptor.forClass(AuthUser.class);

        verify(authUserRepository, times(2)).save(userCaptor.capture());

        var savedUsers = userCaptor.getAllValues();

        AuthUser operator = savedUsers.stream()
                .filter(user -> user.getEmail().equals("operator1@bankflow.com"))
                .findFirst()
                .orElseThrow();

        AuthUser admin = savedUsers.stream()
                .filter(user -> user.getEmail().equals("admin1@bankflow.com"))
                .findFirst()
                .orElseThrow();

        assertEquals("OPERATOR", operator.getRole());
        assertEquals("ADMIN", admin.getRole());

        assertEquals("encoded-password", operator.getPasswordHash());
        assertEquals("encoded-password", admin.getPasswordHash());

        assertEquals("ACTIVE", operator.getStatus());
        assertEquals("ACTIVE", admin.getStatus());
    }

    @Test
    void shouldUpdateExistingInternalAccounts() throws Exception {

        AuthUser existingOperator = new AuthUser(
                "operator1@bankflow.com",
                "old-password",
                "CUSTOMER",
                "ACTIVE"
        );

        AuthUser existingAdmin = new AuthUser(
                "admin1@bankflow.com",
                "old-password",
                "CUSTOMER",
                "ACTIVE"
        );

        when(authUserRepository.findByEmailIgnoreCase("operator1@bankflow.com"))
                .thenReturn(Optional.of(existingOperator));

        when(authUserRepository.findByEmailIgnoreCase("admin1@bankflow.com"))
                .thenReturn(Optional.of(existingAdmin));

        when(passwordEncoder.encode(anyString()))
                .thenReturn("updated-encoded-password");

        CommandLineRunner runner = adminAccountSeeder.createInternalAccounts(
                authUserRepository, passwordEncoder);

        runner.run();

        assertEquals("OPERATOR", existingOperator.getRole());
        assertEquals("ADMIN", existingAdmin.getRole());

        assertEquals("updated-encoded-password",
                existingOperator.getPasswordHash());

        assertEquals("updated-encoded-password",
                existingAdmin.getPasswordHash());

        verify(authUserRepository, times(2)).save(any(AuthUser.class));
        verify(passwordEncoder, times(2)).encode(anyString());
    }
}
