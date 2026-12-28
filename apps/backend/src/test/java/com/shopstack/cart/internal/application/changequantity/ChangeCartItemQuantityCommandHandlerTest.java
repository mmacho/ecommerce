package com.shopstack.cart.internal.application.changequantity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.application.CartResponse;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("Change Cart Item Quantity Command Handler")
class ChangeCartItemQuantityCommandHandlerTest {

	@Mock
	private CartItemQuantityChanger useCase;

	@InjectMocks
	private ChangeCartItemQuantityCommandHandler handler;

	@Test
	void handle_mapsResponse() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		Cart cart = Cart.forUser(userId);
		cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 2);
		ReflectionTestUtils.setField(cart, "version", 0L);
		when(useCase.change(userId, productId, 2, 0L)).thenReturn(cart);

		CartResponse response = handler.handle(new ChangeCartItemQuantityCommand(userId, productId, 2, 0L));
		assertThat(response.itemCount()).isEqualTo(2);
	}

}
