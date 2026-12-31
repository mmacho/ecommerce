package com.shopstack.orders.internal.domain;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaSpecificationExecutor<Order>, JpaRepository<Order, OrderId> {

	@EntityGraph(attributePaths = "items")
	Optional<Order> findByIdempotencyKey(String idempotencyKey);

	/** Page IDs/rows only (no collection join-fetch) so Pageable works safely. */
	Page<Order> findByUserId(UUID userId, Pageable pageable);

	@EntityGraph(attributePaths = "items")
	@Query("select o from Order o where o.id in :ids")
	List<Order> findWithItemsByIdIn(@Param("ids") Collection<UUID> ids);

	@EntityGraph(attributePaths = "items")
	Optional<Order> findWithItemsByIdAndPartitionDate(UUID id, LocalDate partitionDate);

	/**
	 * Cross-partition fallback for legacy/non-v7 IDs. Prefer
	 * {@link #findWithItemsByIdAndPartitionDate(UUID, LocalDate)} when partition date is
	 * known.
	 */
	@EntityGraph(attributePaths = "items")
	@Query("select o from Order o where o.id = :id")
	Optional<Order> findWithItemsById(@Param("id") UUID id);

}
