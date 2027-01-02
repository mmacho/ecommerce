package com.shopstack.cart.internal.application.removeitem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import com.shopstack.shared.error.ApiException;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cart item remover")
class CartItemRemoverTest {

	@Mock
	private CartRepository repository;

	@InjectMocks
	private CartItemRemover remover;

	@Test
	@DisplayName("removes item when version matches")
	void remove_ok() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Cart cart = mock(Cart.class);
		when(cart.getVersion()).thenReturn(2L);
		when(repository.findByUserIdForMutation(userId)).thenReturn(Optional.of(cart));

		Cart result = remover.remove(userId, productId, 2L);

		assertThat(result).isSameAs(cart);
		verify(cart).removeItem(productId);
	}

	@Test
	@DisplayName("throws not found when cart missing")
	void remove_missing_throws() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		when(repository.findByUserIdForMutation(userId)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> remover.remove(userId, UUID.randomUUID(), 0L))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("throws precondition failed on version mismatch")
	void remove_versionMismatch_throws() {
		UUID userId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		Cart cart = mock(Cart.class);
		when(cart.getVersion()).thenReturn(1L);
		when(repository.findByUserIdForMutation(userId)).thenReturn(Optional.of(cart));

		assertThatThrownBy(() -> remover.remove(userId, UUID.randomUUID(), 2L))
			.isInstanceOf(ApiException.PreconditionFailed.class);
	}

}
