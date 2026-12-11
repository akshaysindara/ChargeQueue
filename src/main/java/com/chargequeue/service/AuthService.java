package com.chargequeue.service;

import com.chargequeue.dto.AuthDtos;
import com.chargequeue.entity.Role;
import com.chargequeue.entity.RoleName;
import com.chargequeue.entity.User;
import com.chargequeue.exception.ConflictException;
import com.chargequeue.exception.ResourceNotFoundException;
import com.chargequeue.repository.RoleRepository;
import com.chargequeue.repository.UserRepository;
import com.chargequeue.security.JwtTokenProvider;
import com.chargequeue.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider jwtTokenProvider;

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new ConflictException("An account with this email address already exists.");
        }

        Role driverRole = roleRepository.findByName(RoleName.ROLE_DRIVER)
                .orElseThrow(() -> new ResourceNotFoundException("Default driver role not initialized."));

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(request.getEmail().trim().toLowerCase())
                .mobileNumber(request.getMobileNumber().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .role(driverRole)
                .enabled(true)
                .build();

        User saved = userRepository.save(user);
        String token = jwtTokenProvider.generateTokenForUser(
                saved.getEmail(), saved.getId(), saved.getRole().getName().name());

        return AuthDtos.AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(saved.getId())
                .fullName(saved.getFullName())
                .email(saved.getEmail())
                .role(saved.getRole().getName().name())
                .build();
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().trim().toLowerCase(), request.getPassword())
        );

        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        String token = jwtTokenProvider.generateToken(authentication);

        return AuthDtos.AuthResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .userId(principal.getId())
                .fullName(principal.getFullName())
                .email(principal.getEmail())
                .role(principal.getRoleName())
                .build();
    }
}
