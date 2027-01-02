package com.shopstack.cart.internal.application.changequantity;

import com.shopstack.catalog.api.ProductSnapshot;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartItemQuantityChanger {

	private final CartRepository repository;

	private final CatalogApi catalog;

	@Transactional
	public Cart change(UUID userId, UUID productId, int quantity, Long expectedVersion) {

		if (quantity < 0) {
			throw new ApiException.BadRequest("Quantity must be zero or positive.");
		}
		Cart cart = repository.findByUserIdForMutation(userId)
			.orElseThrow(() -> new ApiException.NotFound("Cart for user %s not found".formatted(userId)));
		if (!expectedVersion.equals(cart.getVersion())) {
			throw new ApiException.PreconditionFailed(
					"Cart for user %s version mismatch. Refresh the resource and retry.".formatted(userId));
		}
		if (quantity > 0) {
			ProductSnapshot product = catalog.getProduct(productId);
			if (product.availableStock() < quantity) {
				throw new ApiException.Conflict(
						"Only %d units of '%s' are available".formatted(product.availableStock(), product.name()));
			}
		}
		cart.changeQuantity(productId, quantity);
		repository.flush();
		return cart;
	}

}
