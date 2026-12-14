package com.buddy.auth.repository;

import com.buddy.auth.entity.RevokedAccessToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface RevokedAccessTokenRepository
        extends JpaRepository<RevokedAccessToken, String> {

    boolean existsByTokenId(String tokenId);

    void deleteByExpiresAtBefore(LocalDateTime expiration);
}
