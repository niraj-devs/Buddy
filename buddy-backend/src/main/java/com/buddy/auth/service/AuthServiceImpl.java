package com.buddy.auth.service;

import com.buddy.auth.dto.LoginRequest;
import com.buddy.auth.dto.LoginResponse;
import com.buddy.auth.dto.RegisterRequest;
import com.buddy.auth.dto.RegisterResponse;
import com.buddy.auth.exception.DuplicateEmailException;
import com.buddy.auth.exception.InvalidCredentialsException;
import com.buddy.auth.exception.InvalidRefreshTokenException;
import org.springframework.security.authentication.BadCredentialsException;
import com.buddy.auth.entity.Role;
import com.buddy.auth.entity.User;
import com.buddy.auth.repository.RoleRepository;
import com.buddy.auth.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Objects;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AccessTokenRevocationService accessTokenRevocationService;

    public AuthServiceImpl(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            AccessTokenRevocationService accessTokenRevocationService) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.accessTokenRevocationService = accessTokenRevocationService;
    }

    @Override
    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateEmailException("Email is already registered");
        }

        String passwordHash = passwordEncoder.encode(request.getPassword());

        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordHash);
        user.setEnabled(true);

        Role role = roleRepository.findByName("STUDENT")
                .orElseThrow(() -> new IllegalStateException(
                        "Default STUDENT role not found"));

        user.getRoles().add(role);

        User savedUser = userRepository.save(user);

        RegisterResponse response = new RegisterResponse();
        response.setUserId(savedUser.getId());
        response.setFirstName(savedUser.getFirstName());
        response.setLastName(savedUser.getLastName());
        response.setEmail(savedUser.getEmail());
        response.setMessage("Registration successful");

        return response;
    }

    @Override
    @Transactional
    public LoginResponse login(LoginRequest request) {

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.email(),
                            request.password()
                    )
            );
        } catch (BadCredentialsException exception) {
            throw new InvalidCredentialsException(
                    "Invalid email or password");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid email or password"));

        String accessToken = jwtService.generateAccessToken(user);
        String refreshToken = refreshTokenService.createRefreshToken(user);

        return new LoginResponse(
                accessToken,
                refreshToken,
                "Bearer",
                jwtService.getAccessTokenTtlSeconds(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRoles().stream()
                        .map(Role::getName)
                        .toList()
        );
    }

    @Override
    @Transactional
    public LoginResponse refresh(String rawRefreshToken) {

        var storedToken =
                refreshTokenService.validateRefreshToken(rawRefreshToken);

        User user = storedToken.getUser();

        String newRefreshToken =
                refreshTokenService.rotateRefreshToken(rawRefreshToken);

        String newAccessToken = jwtService.generateAccessToken(user);

        return new LoginResponse(
                newAccessToken,
                newRefreshToken,
                "Bearer",
                jwtService.getAccessTokenTtlSeconds(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRoles().stream()
                        .map(Role::getName)
                        .toList()
        );
    }

    @Override
    @Transactional
    public void logout(
            String rawRefreshToken,
            String authenticatedEmail,
            String accessTokenId,
            Long accessTokenUserId,
            Instant accessTokenExpiration) {

        User authenticatedUser = userRepository.findByEmail(authenticatedEmail)
                .orElseThrow(() -> new InvalidCredentialsException(
                        "Authenticated user not found"));

        if (!authenticatedUser.getId().equals(accessTokenUserId)) {
            throw new InvalidCredentialsException(
                    "Access token subject does not match authenticated user");
        }

        refreshTokenService.revokeRefreshToken(
                rawRefreshToken,
                authenticatedUser.getId());

        accessTokenRevocationService.revoke(
                accessTokenId,
                accessTokenExpiration);
    }
}
