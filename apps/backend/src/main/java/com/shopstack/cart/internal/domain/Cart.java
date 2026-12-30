package com.shopstack.cart.internal.domain;

import com.shopstack.shared.error.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import com.shopstack.shared.domain.BaseEntity;
import com.shopstack.shared.util.Uuids;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "carts", schema = "cart")
public class Cart extends BaseEntity {

	@Id
	@NotNull
	private UUID id;

	@NotNull
	@Column(name = "user_id", nullable = false, unique = true)
	private UUID userId;

	@Getter(AccessLevel.NONE)
	@OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<@Valid CartItem> items = new ArrayList<>();

	private Cart(UUID userId) {
		this.id = Uuids.v7();
		this.userId = userId;
	}

	public static Cart forUser(UUID userId) {
		return new Cart(userId);
	}

	public void addItem(UUID productId, String productName, BigDecimal unitPrice, int quantity) {
		if (quantity <= 0) {
			throw new ApiException.BadRequest("Quantity must be positive.");
		}
		Optional<CartItem> existing = items.stream().filter(item -> item.getProductId().equals(productId)).findFirst();
		if (existing.isPresent()) {
			existing.get().increase(quantity);
		}
		else {
			CartItem item = new CartItem(productId, productName, unitPrice, quantity);
			item.attachTo(this);
			items.add(item);
		}
	}

	public void changeQuantity(UUID productId, int quantity) {
		CartItem item = requireItem(productId);
		if (quantity <= 0) {
			items.remove(item);
		}
		else {
			item.changeQuantity(quantity);
		}
	}

	public void removeItem(UUID productId) {
		items.remove(requireItem(productId));
	}

	public void clear() {
		items.clear();
	}

	public BigDecimal total() {
		return items.stream().map(CartItem::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private CartItem requireItem(UUID productId) {
		return items.stream()
			.filter(item -> item.getProductId().equals(productId))
			.findFirst()
			.orElseThrow(() -> new ApiException.NotFound("Product %s is not in the cart".formatted(productId)));
	}

	public List<CartItem> getItems() {
		return Collections.unmodifiableList(items);
	}

	public boolean isEmpty() {
		return items.isEmpty();
	}

}
