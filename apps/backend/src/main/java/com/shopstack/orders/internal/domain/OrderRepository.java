package com.shopstack.orders.internal.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface OrderRepository extends JpaSpecificationExecutor<Order>, JpaRepository<Order, UUID> {

	@EntityGraph(attributePaths = "items")
	Optional<Order> findByIdempotencyKey(String idempotencyKey);

	/** Page IDs/rows only (no collection join-fetch) so Pageable works safely. */
	Page<Order> findByUserId(UUID userId, Pageable pageable);

	@EntityGraph(attributePaths = "items")
	List<Order> findWithItemsByIdIn(Collection<UUID> ids);

	@EntityGraph(attributePaths = "items")
	Optional<Order> findWithItemsById(UUID id);

}
