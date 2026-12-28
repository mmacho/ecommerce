package com.shopstack.cart.internal.application.removeitem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.cart.internal.domain.Cart;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("Remove Cart Item Command Handler")
class RemoveCartItemCommandHandlerTest {

	@Mock
	private CartItemRemover useCase;

	@InjectMocks
	private RemoveCartItemCommandHandler handler;

	@Test
	void handle_mapsResponse() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000010");
		Cart cart = Cart.forUser(userId);
		ReflectionTestUtils.setField(cart, "version", 0L);
		when(useCase.remove(userId, productId, 0L)).thenReturn(cart);
		CartResponse response = handler.handle(new RemoveCartItemCommand(userId, productId, 0L));
		assertThat(response.items()).isEmpty();
	}

}
