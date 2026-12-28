package com.shopstack.cart.internal.application.getcart;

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
@DisplayName("Get Cart Query Handler")
class GetCartQueryHandlerTest {

	@Mock
	private CartReader useCase;

	@InjectMocks
	private GetCartQueryHandler handler;

	@Test
	void handle_returnsCart() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Cart cart = Cart.forUser(userId);
		ReflectionTestUtils.setField(cart, "version", 0L);
		when(useCase.getOrEmpty(userId)).thenReturn(cart);
		CartResponse response = handler.handle(new GetCartQuery(userId));
		assertThat(response.items()).isEmpty();
	}

}
