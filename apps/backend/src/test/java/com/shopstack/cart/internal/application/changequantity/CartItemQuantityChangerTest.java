package com.shopstack.cart.internal.application.changequantity;

import com.shopstack.catalog.api.ProductSnapshot;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import com.shopstack.catalog.api.CatalogApi;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cart Item Quantity Changer")
class CartItemQuantityChangerTest {

	private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	private static final UUID PRODUCT_ID = UUID.fromString("00000000-0000-0000-0000-000000000010");

	@Mock
	private CartRepository carts;

	@Mock
	private CatalogApi catalog;

	private CartItemQuantityChanger useCase;

	@BeforeEach
	void setUp() {

		useCase = new CartItemQuantityChanger(carts, catalog);
	}

	@Test
	void change_checksStockAndUpdates() {

		Cart cart = cartWithOneItem();
		when(carts.findByUserIdForMutation(USER_ID)).thenReturn(Optional.of(cart));
		when(catalog.getProduct(PRODUCT_ID)).thenReturn(snapshot(10));

		Cart updated = useCase.change(USER_ID, PRODUCT_ID, 3, 0L);

		assertThat(updated.getItems().getFirst().getQuantity()).isEqualTo(3);
	}

	@Test
	void change_toZeroRemovesItem() {

		Cart cart = cartWithOneItem();
		when(carts.findByUserIdForMutation(USER_ID)).thenReturn(Optional.of(cart));

		Cart updated = useCase.change(USER_ID, PRODUCT_ID, 0, 0L);

		assertThat(updated.getItems()).isEmpty();
		verifyNoInteractions(catalog);
	}

	private static Cart cartWithOneItem() {

		Cart cart = Cart.forUser(USER_ID);
		cart.addItem(PRODUCT_ID, "Keyboard", new BigDecimal("50.00"), 1);
		ReflectionTestUtils.setField(cart, "version", 0L);
		return cart;
	}

	private static ProductSnapshot snapshot(int availableStock) {

		return new ProductSnapshot(PRODUCT_ID, "Keyboard", new BigDecimal("50.00"), availableStock);
	}

}
