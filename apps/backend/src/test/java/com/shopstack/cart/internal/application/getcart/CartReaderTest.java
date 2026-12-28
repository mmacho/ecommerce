package com.shopstack.cart.internal.application.getcart;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cart Reader")
class CartReaderTest {

	private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	@Mock
	private CartRepository carts;

	@InjectMocks
	private CartReader useCase;

	@Test
	void getOrEmpty_returnsExistingCart() {

		Cart cart = Cart.forUser(USER_ID);
		when(carts.findByUserId(USER_ID)).thenReturn(Optional.of(cart));

		Cart result = useCase.getOrEmpty(USER_ID);

		assertThat(result).isSameAs(cart);
	}

	@Test
	void getOrEmpty_returnsEmptyCartWhenMissing() {

		when(carts.findByUserId(USER_ID)).thenReturn(Optional.empty());

		Cart result = useCase.getOrEmpty(USER_ID);

		assertThat(result.getUserId()).isEqualTo(USER_ID);
		assertThat(result.getItems()).isEmpty();
	}

}
