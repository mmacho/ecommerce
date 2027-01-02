package com.shopstack.cart.internal.application.additem;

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
public class CartItemAdder {

	private final CartRepository repository;

	private final CatalogApi catalog;

	@Transactional
	public Cart add(UUID userId, UUID productId, int quantity) {

		if (quantity <= 0) {
			throw new ApiException.BadRequest("Quantity must be positive.");
		}
		ProductSnapshot product = catalog.getProduct(productId);
		if (product.availableStock() < quantity) {
			throw new ApiException.Conflict(
					"Only %d units of '%s' are available".formatted(product.availableStock(), product.name()));
		}
		Cart cart = repository.findByUserIdForMutation(userId).orElseGet(() -> repository.save(Cart.forUser(userId)));
		cart.addItem(productId, product.name(), product.price(), quantity);
		repository.flush();
		return cart;
	}

}
