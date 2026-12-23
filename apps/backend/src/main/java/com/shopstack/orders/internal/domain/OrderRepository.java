package com.shopstack.orders.internal.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderRepository extends JpaRepository<Order, UUID> {

  @EntityGraph(attributePaths = "items")
  Optional<Order> findByIdempotencyKey(String idempotencyKey);

  Optional<Order> findByIdAndUserId(UUID id, UUID userId);

  @EntityGraph(attributePaths = "items")
  Page<Order> findByUserId(UUID userId, Pageable pageable);

  @EntityGraph(attributePaths = "items")
  Optional<Order> findWithItemsById(UUID id);
}
