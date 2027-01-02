package com.shopstack.cart.internal.domain;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CartRepository extends JpaSpecificationExecutor<Cart>, JpaRepository<Cart, UUID> {

	@EntityGraph(attributePaths = "items")
	Optional<Cart> findByUserId(UUID userId);

	@Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
	@EntityGraph(attributePaths = "items")
	@Query("select c from Cart c where c.userId = :userId")
	Optional<Cart> findByUserIdForMutation(UUID userId);

}
