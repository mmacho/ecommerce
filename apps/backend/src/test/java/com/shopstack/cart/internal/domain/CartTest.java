package com.shopstack.cart.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CartTest {

  @Test
  void addItem_addsNewLineAndTotals() {
    Cart cart = Cart.forUser(UUID.randomUUID());
    UUID productId = UUID.randomUUID();

    cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 2);

    assertThat(cart.getItems()).hasSize(1);
    assertThat(cart.getItems().getFirst().getQuantity()).isEqualTo(2);
    assertThat(cart.total()).isEqualByComparingTo("100.00");
  }

  @Test
  void addItem_sameProduct_increasesQuantity() {
    Cart cart = Cart.forUser(UUID.randomUUID());
    UUID productId = UUID.randomUUID();
    cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 1);
    cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 2);
    assertThat(cart.getItems()).hasSize(1);
    assertThat(cart.getItems().getFirst().getQuantity()).isEqualTo(3);
  }

  @Test
  void addItem_rejectsNonPositiveQuantity() {
    Cart cart = Cart.forUser(UUID.randomUUID());
    assertThatThrownBy(() -> cart.addItem(UUID.randomUUID(), "X", BigDecimal.ONE, 0))
        .isInstanceOf(ApiException.BadRequest.class);
  }

  @Test
  void changeQuantity_updatesOrRemoves() {
    Cart cart = Cart.forUser(UUID.randomUUID());
    UUID productId = UUID.randomUUID();
    cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 2);
    cart.changeQuantity(productId, 5);
    assertThat(cart.getItems().getFirst().getQuantity()).isEqualTo(5);
    cart.changeQuantity(productId, 0);
    assertThat(cart.getItems()).isEmpty();
  }

  @Test
  void changeQuantity_missingProduct_throwsNotFound() {
    Cart cart = Cart.forUser(UUID.randomUUID());
    assertThatThrownBy(() -> cart.changeQuantity(UUID.randomUUID(), 1))
        .isInstanceOf(ApiException.NotFound.class);
  }

  @Test
  void removeItem_removesLine() {
    Cart cart = Cart.forUser(UUID.randomUUID());
    UUID productId = UUID.randomUUID();
    cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 1);
    cart.removeItem(productId);
    assertThat(cart.getItems()).isEmpty();
  }

  @Test
  void clear_emptiesCart() {
    Cart cart = Cart.forUser(UUID.randomUUID());
    cart.addItem(UUID.randomUUID(), "A", new BigDecimal("10.00"), 1);
    cart.addItem(UUID.randomUUID(), "B", new BigDecimal("20.00"), 1);
    cart.clear();
    assertThat(cart.getItems()).isEmpty();
    assertThat(cart.total()).isEqualByComparingTo("0.00");
  }
}
