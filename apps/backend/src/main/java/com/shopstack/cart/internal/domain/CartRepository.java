package com.shopstack.cart.internal.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CartRepository extends JpaSpecificationExecutor<Cart>, JpaRepository<Cart, UUID> {

	@EntityGraph(attributePaths = "items")
	Optional<Cart> findByUserId(UUID userId);

}
