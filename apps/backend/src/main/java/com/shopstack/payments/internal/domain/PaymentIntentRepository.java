package com.shopstack.payments.internal.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentIntentRepository extends JpaRepository<PaymentIntent, UUID> {

  Optional<PaymentIntent> findByIdempotencyKey(String idempotencyKey);
}
