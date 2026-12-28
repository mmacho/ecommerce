package com.shopstack.cart.internal.application.clearcart;

import com.shopstack.cart.internal.domain.CartRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartClearer {

	private final CartRepository repository;

	@Transactional
	public void clear(UUID userId) {
		repository.findByUserId(userId).ifPresent(cart -> {
			cart.clear();
			repository.save(cart);
		});
	}

}
