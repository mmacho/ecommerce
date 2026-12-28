package com.shopstack.payments.internal.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface PaymentIntentRepository
		extends JpaSpecificationExecutor<PaymentIntent>, JpaRepository<PaymentIntent, UUID> {

	Optional<PaymentIntent> findByIdempotencyKey(String idempotencyKey);

}
