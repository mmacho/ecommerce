package com.shopstack.cart.internal.application.changequantity;

import com.shopstack.cart.internal.application.CartResponseMapper;
import com.shopstack.cart.internal.application.CartResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class ChangeCartItemQuantityCommandHandler {

	private final CartItemQuantityChanger changer;

	public CartResponse handle(@Valid ChangeCartItemQuantityCommand command) {
		return CartResponseMapper
			.from(changer.change(command.userId(), command.productId(), command.quantity(), command.expectedVersion()));
	}

}
