package com.buddy.auth.service;

import com.buddy.auth.entity.RevokedAccessToken;
import com.buddy.auth.repository.RevokedAccessTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AccessTokenRevocationServiceTest {

    private RevokedAccessTokenRepository repository;
    private AccessTokenRevocationService service;

    @BeforeEach
    void setUp() {
        repository = mock(RevokedAccessTokenRepository.class);
        service = new AccessTokenRevocationService(repository);
    }

    @Test
    void revokeShouldDeleteExpiredTokensAndSaveRevocation() {
        Instant expiration = Instant.parse("2027-01-01T10:00:00Z");

        service.revoke("token-123", expiration);

        verify(repository).deleteByExpiresAtBefore(any(LocalDateTime.class));

        verify(repository).save(argThat(token ->
                "token-123".equals(token.getTokenId())
                        && LocalDateTime.ofInstant(expiration, ZoneOffset.UTC)
                        .equals(token.getExpiresAt())
        ));
    }

    @Test
    void revokeShouldDeleteExpiredTokensBeforeSaving() {
        Instant expiration = Instant.now().plusSeconds(900);

        service.revoke("token-123", expiration);

        var inOrder = inOrder(repository);
        inOrder.verify(repository)
                .deleteByExpiresAtBefore(any(LocalDateTime.class));
        inOrder.verify(repository).save(any(RevokedAccessToken.class));
    }

    @Test
    void revokeShouldRejectNullTokenId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.revoke(null, Instant.now().plusSeconds(900))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void revokeShouldRejectBlankTokenId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.revoke("   ", Instant.now().plusSeconds(900))
        );

        verifyNoInteractions(repository);
    }

    @Test
    void revokeShouldRejectNullExpiration() {
        assertThrows(
                IllegalArgumentException.class,
                () -> service.revoke("token-123", null)
        );

        verifyNoInteractions(repository);
    }

    @Test
    void isRevokedShouldReturnTrueWhenTokenExists() {
        when(repository.existsByTokenId("token-123")).thenReturn(true);

        assertTrue(service.isRevoked("token-123"));

        verify(repository).existsByTokenId("token-123");
    }

    @Test
    void isRevokedShouldReturnFalseWhenTokenDoesNotExist() {
        when(repository.existsByTokenId("unknown-token")).thenReturn(false);

        assertFalse(service.isRevoked("unknown-token"));

        verify(repository).existsByTokenId("unknown-token");
    }

    @Test
    void isRevokedShouldReturnFalseForNullTokenId() {
        assertFalse(service.isRevoked(null));

        verify(repository, never()).existsByTokenId(anyString());
    }
}