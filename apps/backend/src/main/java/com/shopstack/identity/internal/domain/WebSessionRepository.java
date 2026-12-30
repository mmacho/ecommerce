package com.shopstack.identity.internal.domain;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WebSessionRepository extends JpaRepository<WebSession, UUID> {

	Optional<WebSession> findByIdAndRevokedAtIsNullAndExpiresAtAfter(UUID id, Instant now);

}
