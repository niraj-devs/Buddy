package com.buddy.auth.service;

import com.buddy.auth.entity.RevokedAccessToken;
import com.buddy.auth.repository.RevokedAccessTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class AccessTokenRevocationService {

    private final RevokedAccessTokenRepository repository;

    public AccessTokenRevocationService(
            RevokedAccessTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void revoke(String tokenId, Instant expiration) {
        if (tokenId == null || tokenId.isBlank() || expiration == null) {
            throw new IllegalArgumentException(
                    "Token ID and expiration are required");
        }

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        repository.deleteByExpiresAtBefore(now);

        RevokedAccessToken revokedToken = new RevokedAccessToken();
        revokedToken.setTokenId(tokenId);
        revokedToken.setExpiresAt(
                LocalDateTime.ofInstant(expiration, ZoneOffset.UTC));

        repository.save(revokedToken);
    }

    @Transactional(readOnly = true)
    public boolean isRevoked(String tokenId) {
        return tokenId != null
                && repository.existsByTokenId(tokenId);
    }
}
