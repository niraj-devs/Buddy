package com.buddy.auth.service;

import com.buddy.auth.entity.RefreshToken;
import com.buddy.auth.entity.User;
import com.buddy.auth.exception.InvalidRefreshTokenException;
import com.buddy.auth.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RefreshTokenServiceTest {

    private RefreshTokenRepository repository;
    private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        repository = mock(RefreshTokenRepository.class);
        service = new RefreshTokenService(repository, 7);
    }

    @Test
    void constructorShouldRejectNonPositiveTtl() {
        assertThrows(
                IllegalArgumentException.class,
                () -> new RefreshTokenService(repository, 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new RefreshTokenService(repository, -1)
        );
    }

    @Test
    void createRefreshTokenShouldStoreHashedToken() {
        User user = createUser();

        String rawToken = service.createRefreshToken(user);

        assertNotNull(rawToken);
        assertFalse(rawToken.isBlank());

        var captor = org.mockito.ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());

        RefreshToken saved = captor.getValue();

        assertEquals(user, saved.getUser());
        assertEquals(service.hashToken(rawToken), saved.getTokenHash());
        assertNotEquals(rawToken, saved.getTokenHash());
        assertTrue(saved.getExpiresAt().isAfter(LocalDateTime.now()));
        assertFalse(saved.isRevoked());
    }

    @Test
    void hashTokenShouldBeDeterministic() {
        String token = "sample-refresh-token";

        assertEquals(
                service.hashToken(token),
                service.hashToken(token)
        );

        assertNotEquals(
                service.hashToken(token),
                service.hashToken("another-token")
        );
    }

    @Test
    void validateShouldReturnValidToken() {
        String rawToken = "valid-token";
        RefreshToken stored = createStoredToken();

        when(repository.findByTokenHash(service.hashToken(rawToken)))
                .thenReturn(Optional.of(stored));

        RefreshToken result = service.validateRefreshToken(rawToken);

        assertSame(stored, result);

        verify(repository).findByTokenHash(service.hashToken(rawToken));
        verify(repository, never()).findByTokenHashForUpdate(any());
    }

    @Test
    void validateShouldRejectNullOrBlankToken() {
        assertThrows(
                InvalidRefreshTokenException.class,
                () -> service.validateRefreshToken(null)
        );

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> service.validateRefreshToken(" ")
        );

        verifyNoInteractions(repository);
    }

    @Test
    void validateShouldRejectUnknownToken() {
        when(repository.findByTokenHash(any()))
                .thenReturn(Optional.empty());

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> service.validateRefreshToken("unknown-token")
        );
    }

    @Test
    void validateShouldRejectRevokedToken() {
        RefreshToken stored = createStoredToken();
        stored.setRevoked(true);

        when(repository.findByTokenHash(any()))
                .thenReturn(Optional.of(stored));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> service.validateRefreshToken("revoked-token")
        );
    }

    @Test
    void validateShouldRejectExpiredToken() {
        RefreshToken stored = createStoredToken();
        stored.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(repository.findByTokenHash(any()))
                .thenReturn(Optional.of(stored));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> service.validateRefreshToken("expired-token")
        );
    }

    @Test
    void validateShouldRejectDisabledAccount() {
        User user = createUser();
        user.setEnabled(false);

        RefreshToken stored = createStoredToken();
        stored.setUser(user);

        when(repository.findByTokenHash(any()))
                .thenReturn(Optional.of(stored));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> service.validateRefreshToken("disabled-user-token")
        );
    }

    @Test
    void validateForUpdateShouldUseLockedRepositoryLookup() {
        String rawToken = "locked-token";
        RefreshToken stored = createStoredToken();

        when(repository.findByTokenHashForUpdate(service.hashToken(rawToken)))
                .thenReturn(Optional.of(stored));

        assertSame(
                stored,
                service.validateRefreshTokenForUpdate(rawToken)
        );

        verify(repository).findByTokenHashForUpdate(
                service.hashToken(rawToken)
        );
        verify(repository, never()).findByTokenHash(any());
    }

    @Test
    void rotateShouldRevokeOldTokenAndCreateNewToken() {
        String rawToken = "old-refresh-token";
        RefreshToken stored = createStoredToken();

        when(repository.findByTokenHashForUpdate(service.hashToken(rawToken)))
                .thenReturn(Optional.of(stored));

        String newToken = service.rotateRefreshToken(rawToken);

        assertNotNull(newToken);
        assertNotEquals(rawToken, newToken);
        assertTrue(stored.isRevoked());

        verify(repository).saveAndFlush(stored);
        verify(repository).save(argThat(token ->
                token.getUser().equals(stored.getUser())
                        && token.getTokenHash().equals(service.hashToken(newToken))
                        && !token.isRevoked()
        ));
    }

    @Test
    void revokeShouldRejectDifferentUser() {
        String rawToken = "another-users-token";
        RefreshToken stored = createStoredToken();

        when(repository.findByTokenHashForUpdate(service.hashToken(rawToken)))
                .thenReturn(Optional.of(stored));

        assertThrows(
                InvalidRefreshTokenException.class,
                () -> service.revokeRefreshToken(rawToken, 99L)
        );

        assertFalse(stored.isRevoked());
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void revokeShouldRevokeTokenForExpectedUser() {
        String rawToken = "owned-token";
        RefreshToken stored = createStoredToken();

        when(repository.findByTokenHashForUpdate(service.hashToken(rawToken)))
                .thenReturn(Optional.of(stored));

        service.revokeRefreshToken(rawToken, 42L);

        assertTrue(stored.isRevoked());
        verify(repository).saveAndFlush(stored);
    }

    private User createUser() {
        User user = new User();
        user.setId(42L);
        user.setEmail("test@buddy.com");
        user.setEnabled(true);
        return user;
    }

    private RefreshToken createStoredToken() {
        RefreshToken token = new RefreshToken();
        token.setUser(createUser());
        token.setTokenHash("stored-hash");
        token.setExpiresAt(LocalDateTime.now().plusDays(7));
        token.setRevoked(false);
        return token;
    }
}