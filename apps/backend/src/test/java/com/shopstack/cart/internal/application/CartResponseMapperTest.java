package com.shopstack.cart.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Cart response mapper")
class CartResponseMapperTest {

	@Test
	@DisplayName("maps cart with null version to zero and computes totals")
	void from_nullVersion_maps() {
		Cart cart = mock(Cart.class);
		CartItem item = mock(CartItem.class);
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		when(item.getProductId()).thenReturn(productId);
		when(item.getProductName()).thenReturn("Keyboard");
		when(item.getUnitPrice()).thenReturn(new BigDecimal("50.00"));
		when(item.getQuantity()).thenReturn(2);
		when(item.subtotal()).thenReturn(new BigDecimal("100.00"));
		when(cart.getItems()).thenReturn(List.of(item));
		when(cart.total()).thenReturn(new BigDecimal("100.00"));
		when(cart.getVersion()).thenReturn(null);

		CartResponse response = CartResponseMapper.from(cart);

		assertThat(response.version()).isZero();
		assertThat(response.itemCount()).isEqualTo(2);
		assertThat(response.total()).isEqualByComparingTo("100.00");
		assertThat(response.items()).hasSize(1);
		CartResponse.Line line = response.items().get(0);
		assertThat(line.productId()).isEqualTo(productId);
		assertThat(line.productName()).isEqualTo("Keyboard");
		assertThat(line.unitPrice()).isEqualByComparingTo("50.00");
		assertThat(line.quantity()).isEqualTo(2);
		assertThat(line.subtotal()).isEqualByComparingTo("100.00");
	}

	@Test
	@DisplayName("maps cart version when present")
	void from_withVersion_mapsVersion() {
		Cart cart = mock(Cart.class);
		when(cart.getItems()).thenReturn(List.of());
		when(cart.total()).thenReturn(BigDecimal.ZERO);
		when(cart.getVersion()).thenReturn(4L);

		assertThat(CartResponseMapper.from(cart).version()).isEqualTo(4L);
	}

}
