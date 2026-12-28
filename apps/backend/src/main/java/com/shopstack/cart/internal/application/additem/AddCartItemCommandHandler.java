package com.shopstack.cart.internal.application.additem;

import com.shopstack.cart.internal.application.CartResponseMapper;
import com.shopstack.cart.internal.application.CartResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class AddCartItemCommandHandler {

	private final CartItemAdder cartItemAdder;

	public CartResponse handle(@Valid AddCartItemCommand command) {
		return CartResponseMapper.from(cartItemAdder.add(command.userId(), command.productId(), command.quantity()));
	}

}
