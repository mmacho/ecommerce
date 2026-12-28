package com.shopstack.cart.internal.application.getcart;

import com.shopstack.cart.internal.application.CartResponseMapper;
import com.shopstack.cart.internal.application.CartResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

@Component
@Validated
@RequiredArgsConstructor
public class GetCartQueryHandler {

	private final CartReader reader;

	public CartResponse handle(@Valid GetCartQuery query) {
		return CartResponseMapper.from(reader.getOrEmpty(query.userId()));
	}

}
