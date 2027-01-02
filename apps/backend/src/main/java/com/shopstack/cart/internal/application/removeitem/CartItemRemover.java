package com.shopstack.cart.internal.application.removeitem;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartItemRemover {

	private final CartRepository repository;

	@Transactional
	public Cart remove(UUID userId, UUID productId, Long expectedVersion) {
		Cart cart = repository.findByUserIdForMutation(userId)
			.orElseThrow(() -> new ApiException.NotFound("Cart for user %s not found".formatted(userId)));
		if (!expectedVersion.equals(cart.getVersion())) {
			throw new ApiException.PreconditionFailed(
					"Cart for user %s version mismatch. Refresh the resource and retry.".formatted(userId));
		}
		cart.removeItem(productId);
		repository.flush();
		return cart;
	}

}
