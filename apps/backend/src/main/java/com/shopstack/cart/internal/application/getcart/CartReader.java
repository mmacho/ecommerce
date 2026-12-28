package com.shopstack.cart.internal.application.getcart;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartReader {

	private final CartRepository repository;

	@Transactional(readOnly = true)
	public Cart getOrEmpty(UUID userId) {
		return repository.findByUserId(userId).orElseGet(() -> Cart.forUser(userId));
	}

}
