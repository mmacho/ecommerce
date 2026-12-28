package com.shopstack.cart.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.cart.internal.support.CartMother;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Cart (domain)")
class CartTest {

	@Test
	@DisplayName("adds a new line and computes total")
	void addItem_addsNewLineAndTotals() {
		Cart cart = CartMother.emptyForDefaultUser();

		cart.addItem(CartMother.PRODUCT_ID, "Keyboard", new BigDecimal("50.00"), 2);

		assertThat(cart.getItems()).hasSize(1);
		assertThat(cart.getItems().getFirst().getQuantity()).isEqualTo(2);
		assertThat(cart.total()).isEqualByComparingTo("100.00");
	}

	@Test
	@DisplayName("increases quantity when same product is added again")
	void addItem_sameProduct_increasesQuantity() {
		Cart cart = CartMother.withKeyboardItem(1);

		cart.addItem(CartMother.PRODUCT_ID, "Keyboard", new BigDecimal("50.00"), 2);

		assertThat(cart.getItems()).hasSize(1);
		assertThat(cart.getItems().getFirst().getQuantity()).isEqualTo(3);
	}

	@Test
	@DisplayName("rejects non-positive quantity")
	void addItem_rejectsNonPositiveQuantity() {
		Cart cart = CartMother.emptyForDefaultUser();

		assertThatThrownBy(() -> cart.addItem(CartMother.PRODUCT_ID, "X", BigDecimal.ONE, 0))
			.isInstanceOf(ApiException.BadRequest.class);
	}

	@Test
	@DisplayName("changes quantity or removes line when quantity is zero")
	void changeQuantity_updatesOrRemoves() {
		Cart cart = CartMother.withKeyboardItem(2);

		cart.changeQuantity(CartMother.PRODUCT_ID, 5);
		assertThat(cart.getItems().getFirst().getQuantity()).isEqualTo(5);

		cart.changeQuantity(CartMother.PRODUCT_ID, 0);
		assertThat(cart.getItems()).isEmpty();
	}

	@Test
	@DisplayName("rejects quantity change for missing product")
	void changeQuantity_missingProduct_throwsNotFound() {
		Cart cart = CartMother.emptyForDefaultUser();

		assertThatThrownBy(() -> cart.changeQuantity(CartMother.PRODUCT_ID, 1))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	@DisplayName("removes an existing line")
	void removeItem_removesLine() {
		Cart cart = CartMother.withKeyboardItem(1);

		cart.removeItem(CartMother.PRODUCT_ID);

		assertThat(cart.getItems()).isEmpty();
	}

	@Test
	@DisplayName("clears cart and resets total")
	void clear_emptiesCart() {
		Cart cart = CartMother.withKeyboardItem(1);
		cart.addItem(CartMother.PRODUCT_ID_2, "B", new BigDecimal("20.00"), 1);

		cart.clear();

		assertThat(cart.getItems()).isEmpty();
		assertThat(cart.total()).isEqualByComparingTo("0.00");
	}

}
