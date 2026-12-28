package com.shopstack.cart.internal.application.clearcart;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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
import org.mockito.ArgumentMatchers;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cart clearer")
class CartClearerTest {

	@Mock
	private CartRepository repository;

	@InjectMocks
	private CartClearer clearer;

	@Test
	@DisplayName("clears and saves cart when present")
	void clear_present_clearsAndSaves() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Cart cart = mock(Cart.class);
		when(repository.findByUserId(userId)).thenReturn(Optional.of(cart));

		clearer.clear(userId);

		verify(cart).clear();
		verify(repository).save(cart);
	}

	@Test
	@DisplayName("does nothing when cart missing")
	void clear_missing_noop() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		when(repository.findByUserId(userId)).thenReturn(Optional.empty());

		clearer.clear(userId);

		verify(repository, never()).save(ArgumentMatchers.any());
	}

}
