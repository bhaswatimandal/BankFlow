package com.bankflow.auth.config;

import com.bankflow.auth.entity.AuthUser;
import com.bankflow.auth.repository.AuthUserRepository;
import com.bankflow.auth.utils.AuthConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminAccountSeeder {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(AdminAccountSeeder.class);

    @Bean
    public CommandLineRunner createInternalAccounts(
            AuthUserRepository authUserRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

        	createAccount(
        	        authUserRepository,
        	        passwordEncoder,
        	        "operator1@bankflow.com",
        	        "Operator@BankFlow2026",
        	        "OPERATOR"
        	);

        	createAccount(
        	        authUserRepository,
        	        passwordEncoder,
        	        "admin1@bankflow.com",
        	        "Admin@BankFlow2026",
        	        "ADMIN"
        	);
        };
    }

    private void createAccount(
            AuthUserRepository repository,
            PasswordEncoder passwordEncoder,
            String email,
            String rawPassword,
            String role) {

        AuthUser user = repository.findByEmailIgnoreCase(email)
                .orElse(null);

        if (user != null) {
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
            user.setRole(role);
            repository.save(user);

            LOGGER.info("{} account password updated.", role);
            return;
        }

        AuthUser newUser = new AuthUser(
                email,
                passwordEncoder.encode(rawPassword),
                role,
                AuthConstants.DEFAULT_USER_STATUS
        );

        repository.save(newUser);

        LOGGER.info("{} account created successfully.", role);
    }
}