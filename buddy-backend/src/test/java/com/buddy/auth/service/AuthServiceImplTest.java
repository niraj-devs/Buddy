package com.buddy.auth.service;

import com.buddy.auth.dto.*;
import com.buddy.auth.entity.*;
import com.buddy.auth.exception.*;
import com.buddy.auth.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AuthServiceImplTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private PasswordEncoder passwordEncoder;
    private AuthenticationManager authenticationManager;
    private JwtService jwtService;
    private RefreshTokenService refreshTokenService;
    private AccessTokenRevocationService accessTokenRevocationService;

    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        authenticationManager = mock(AuthenticationManager.class);
        jwtService = mock(JwtService.class);
        refreshTokenService = mock(RefreshTokenService.class);
        accessTokenRevocationService =
                mock(AccessTokenRevocationService.class);

        authService = new AuthServiceImpl(
                userRepository,
                roleRepository,
                passwordEncoder,
                authenticationManager,
                jwtService,
                refreshTokenService,
                accessTokenRevocationService
        );
    }

    @Test
    void registerShouldCreateStudentAccount() {
        RegisterRequest request = registerRequest();
        Role role = studentRole();
        User savedUser = user();

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(false);
        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("encoded-password");
        when(roleRepository.findByName("STUDENT"))
                .thenReturn(Optional.of(role));
        when(userRepository.save(any(User.class)))
                .thenReturn(savedUser);

        RegisterResponse response = authService.register(request);

        assertEquals(42L, response.getUserId());
        assertEquals("Niraj", response.getFirstName());
        assertEquals("Rana", response.getLastName());
        assertEquals("test@buddy.com", response.getEmail());
        assertEquals("Registration successful", response.getMessage());

        verify(passwordEncoder).encode(request.getPassword());
        verify(userRepository).save(argThat(saved ->
                saved.getPasswordHash().equals("encoded-password")
                        && saved.isEnabled()
                        && saved.getRoles().contains(role)
        ));
    }

    @Test
    void registerShouldRejectDuplicateEmail() {
        RegisterRequest request = registerRequest();

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(true);

        assertThrows(
                DuplicateEmailException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder, roleRepository);
    }

    @Test
    void registerShouldFailWhenStudentRoleIsMissing() {
        RegisterRequest request = registerRequest();

        when(userRepository.existsByEmail(request.getEmail()))
                .thenReturn(false);
        when(passwordEncoder.encode(request.getPassword()))
                .thenReturn("encoded-password");
        when(roleRepository.findByName("STUDENT"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> authService.register(request)
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void loginShouldReturnAccessAndRefreshTokens() {
        User user = user();
        Authentication authentication =
                mock(Authentication.class);

        when(authenticationManager.authenticate(any()))
                .thenReturn(authentication);
        when(authentication.getName()).thenReturn(user.getEmail());
        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));
        when(jwtService.generateAccessToken(user))
                .thenReturn("access-token");
        when(refreshTokenService.createRefreshToken(user))
                .thenReturn("refresh-token");
        when(jwtService.getAccessTokenTtlSeconds())
                .thenReturn(900L);

        LoginResponse response = authService.login(
                new LoginRequest(user.getEmail(), "password")
        );

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());
        assertEquals(user.getEmail(), response.email());
        assertTrue(response.roles().contains("STUDENT"));
    }

    @Test
    void loginShouldRejectBadCredentials() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.login(
                        new LoginRequest("test@buddy.com", "wrong")
                )
        );

        verify(userRepository, never()).findByEmail(anyString());
    }

    @Test
    void loginShouldFailWhenAuthenticatedUserIsMissing() {
        Authentication authentication =
                mock(Authentication.class);

        when(authenticationManager.authenticate(any()))
                .thenReturn(authentication);
        when(authentication.getName()).thenReturn("missing@buddy.com");
        when(userRepository.findByEmail("missing@buddy.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.login(
                        new LoginRequest("missing@buddy.com", "password")
                )
        );
    }

    @Test
    void refreshShouldRotateTokens() {
        User user = user();
        RefreshToken storedToken = new RefreshToken();
        storedToken.setUser(user);

        when(refreshTokenService.validateRefreshToken("old-refresh"))
                .thenReturn(storedToken);
        when(refreshTokenService.rotateRefreshToken("old-refresh"))
                .thenReturn("new-refresh");
        when(jwtService.generateAccessToken(user))
                .thenReturn("new-access");
        when(jwtService.getAccessTokenTtlSeconds())
                .thenReturn(900L);

        LoginResponse response = authService.refresh("old-refresh");

        assertEquals("new-access", response.accessToken());
        assertEquals("new-refresh", response.refreshToken());
        assertEquals(user.getEmail(), response.email());

        verify(refreshTokenService).validateRefreshToken("old-refresh");
        verify(refreshTokenService).rotateRefreshToken("old-refresh");
    }

    @Test
    void refreshShouldStopWhenTokenValidationFails() {
        when(refreshTokenService.validateRefreshToken("invalid"))
                .thenThrow(new InvalidRefreshTokenException("Invalid"));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> authService.refresh("invalid")
        );

        verify(refreshTokenService, never()).rotateRefreshToken(anyString());
        verifyNoInteractions(jwtService);
    }

    @Test
    void logoutShouldRevokeRefreshAndAccessTokens() {
        User user = user();
        Instant expiration = Instant.now().plusSeconds(900);

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        assertDoesNotThrow(() -> authService.logout(
                "refresh-token",
                user.getEmail(),
                "access-token-id",
                user.getId(),
                expiration
        ));

        verify(refreshTokenService)
                .revokeRefreshToken("refresh-token", user.getId());
        verify(accessTokenRevocationService)
                .revoke("access-token-id", expiration);
    }

    @Test
    void logoutShouldRejectMismatchedAccessTokenUserId() {
        User user = user();

        when(userRepository.findByEmail(user.getEmail()))
                .thenReturn(Optional.of(user));

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.logout(
                        "refresh-token",
                        user.getEmail(),
                        "access-token-id",
                        99L,
                        Instant.now().plusSeconds(900)
                )
        );

        verifyNoInteractions(
                refreshTokenService,
                accessTokenRevocationService
        );
    }

    @Test
    void logoutShouldRejectMissingAuthenticatedUser() {
        when(userRepository.findByEmail("missing@buddy.com"))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidCredentialsException.class,
                () -> authService.logout(
                        "refresh-token",
                        "missing@buddy.com",
                        "access-token-id",
                        42L,
                        Instant.now().plusSeconds(900)
                )
        );

        verifyNoInteractions(
                refreshTokenService,
                accessTokenRevocationService
        );
    }

    private RegisterRequest registerRequest() {
        RegisterRequest request = new RegisterRequest();
        request.setFirstName("Niraj");
        request.setLastName("Rana");
        request.setEmail("test@buddy.com");
        request.setPassword("password123");
        return request;
    }

    private Role studentRole() {
        Role role = new Role();
        role.setName("STUDENT");
        return role;
    }

    private User user() {
        Role role = studentRole();

        User user = new User();
        user.setId(42L);
        user.setFirstName("Niraj");
        user.setLastName("Rana");
        user.setEmail("test@buddy.com");
        user.setEnabled(true);
        user.setRoles(Set.of(role));

        return user;
    }
}