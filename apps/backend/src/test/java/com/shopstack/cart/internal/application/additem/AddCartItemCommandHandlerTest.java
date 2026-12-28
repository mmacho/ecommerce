package com.shopstack.cart.internal.application.additem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.application.CartResponse;
import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.support.CartMother;
import com.shopstack.cart.internal.support.ProductSnapshotMother;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("AddCartItemCommandHandler")
class AddCartItemCommandHandlerTest {

	@Mock
	private CartItemAdder cartItemAdder;

	@InjectMocks
	private AddCartItemCommandHandler handler;

	@Test
	@DisplayName("delegates to use case and maps cart response")
	void handle_delegatesAndMapsResponse() {
		Cart cart = CartMother.withKeyboardItem(2);
		ReflectionTestUtils.setField(cart, "version", 0L);
		when(cartItemAdder.add(CartMother.DEFAULT_USER_ID, ProductSnapshotMother.PRODUCT_ID, 2)).thenReturn(cart);

		CartResponse response = handler
			.handle(new AddCartItemCommand(CartMother.DEFAULT_USER_ID, ProductSnapshotMother.PRODUCT_ID, 2));

		assertThat(response.total()).isEqualByComparingTo("100.00");
	}

}
