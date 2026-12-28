package com.shopstack.cart.internal.application.removeitem;

import com.shopstack.cart.internal.application.CartResponseMapper;
import com.shopstack.cart.internal.application.CartResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class RemoveCartItemCommandHandler {

	private final CartItemRemover remover;

	public CartResponse handle(@Valid RemoveCartItemCommand command) {
		return CartResponseMapper
			.from(remover.remove(command.userId(), command.productId(), command.expectedVersion()));
	}

}
