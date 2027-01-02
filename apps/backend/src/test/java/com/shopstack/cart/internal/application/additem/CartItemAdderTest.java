package com.shopstack.cart.internal.application.additem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import com.shopstack.cart.internal.support.CartMother;
import com.shopstack.cart.internal.support.ProductSnapshotMother;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.shared.error.ApiException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("CartItemAdder")
class CartItemAdderTest {

	@Mock
	private CartRepository carts;

	@Mock
	private CatalogApi catalog;

	private CartItemAdder useCase;

	@BeforeEach
	void setUp() {

		useCase = new CartItemAdder(carts, catalog);
	}

	@Test
	@DisplayName("creates cart and adds line when cart does not exist")
	void add_createsCartAndAddsLine() {

		when(catalog.getProduct(ProductSnapshotMother.PRODUCT_ID)).thenReturn(ProductSnapshotMother.keyboard(10));
		when(carts.findByUserIdForMutation(CartMother.DEFAULT_USER_ID)).thenReturn(Optional.empty());
		when(carts.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

		Cart cart = useCase.add(CartMother.DEFAULT_USER_ID, ProductSnapshotMother.PRODUCT_ID, 2);

		assertThat(cart.getItems()).hasSize(1);
		assertThat(cart.total()).isEqualByComparingTo("100.00");
		verify(carts).save(any(Cart.class));
	}

	@Test
	@DisplayName("rejects add when stock is insufficient")
	void add_rejectsInsufficientStock() {

		when(catalog.getProduct(ProductSnapshotMother.PRODUCT_ID)).thenReturn(ProductSnapshotMother.keyboard(1));

		assertThatThrownBy(() -> useCase.add(CartMother.DEFAULT_USER_ID, ProductSnapshotMother.PRODUCT_ID, 2))
			.isInstanceOf(ApiException.Conflict.class)
			.hasMessageContaining("Only 1 units");
		verifyNoInteractions(carts);
	}

	@Test
	@DisplayName("rejects non-positive quantity before loading catalog/cart")
	void add_rejectsNonPositiveQuantity() {

		assertThatThrownBy(() -> useCase.add(CartMother.DEFAULT_USER_ID, ProductSnapshotMother.PRODUCT_ID, 0))
			.isInstanceOf(ApiException.BadRequest.class);
		verifyNoInteractions(catalog, carts);
	}

}
