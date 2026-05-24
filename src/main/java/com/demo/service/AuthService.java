package com.demo.service;

import com.demo.dto.AuthRequest;
import com.demo.dto.AuthResponse;
import com.demo.dto.RegisterRequest;
import com.demo.entity.User;
import com.demo.repository.UserRepository;
import com.demo.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("Username already taken");
        }

        var user = new User();
        user.setUsername(request.username());
        user.setPassword(passwordEncoder.encode(request.password()));
        // Default role is USER; ADMIN must be granted separately
        user.setRoles(Set.of("ROLE_USER"));

        userRepository.save(user);
        String token = jwtUtil.generateToken(user);
        return new AuthResponse(token, user.getUsername(), user.getRoles());
    }

    public AuthResponse login(AuthRequest request) {
        // Throws BadCredentialsException if invalid - Spring handles the 401
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password())
        );

        var user = (User) userDetailsService().loadUserByUsername(request.username());
        String token = jwtUtil.generateToken(user);
        return new AuthResponse(token, user.getUsername(), user.getRoles());
    }

    // Avoid circular dep by referencing via userRepository directly
    private UserDetailsServiceImpl userDetailsService() {
        return new UserDetailsServiceImpl(userRepository);
    }
}
