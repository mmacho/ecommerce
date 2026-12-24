package com.shopstack.cart.internal.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CartServiceTest {

  private final CartRepository carts = mock(CartRepository.class);
  private final CatalogApi catalog = mock(CatalogApi.class);
  private final CartService service = new CartService(carts, catalog);

  @Test
  void getCart_returnsExistingOrNew() {
    UUID userId = UUID.randomUUID();
    when(carts.findByUserId(userId)).thenReturn(Optional.empty());
    Cart cart = service.getCart(userId);
    assertThat(cart.getUserId()).isEqualTo(userId);
  }

  @Test
  void addItem_createsCartAndAddsLine() {
    UUID userId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    when(catalog.getProduct(productId))
        .thenReturn(
            new CatalogApi.ProductSnapshot(productId, "Keyboard", new BigDecimal("50.00"), 10));
    when(carts.findByUserId(userId)).thenReturn(Optional.empty());
    when(carts.save(any(Cart.class))).thenAnswer(inv -> inv.getArgument(0));

    Cart cart = service.addItem(userId, productId, 2);

    assertThat(cart.getItems()).hasSize(1);
    assertThat(cart.total()).isEqualByComparingTo("100.00");
    verify(carts).save(any(Cart.class));
  }

  @Test
  void addItem_rejectsInsufficientStock() {
    UUID userId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    when(catalog.getProduct(productId))
        .thenReturn(
            new CatalogApi.ProductSnapshot(productId, "Keyboard", new BigDecimal("50.00"), 1));

    assertThatThrownBy(() -> service.addItem(userId, productId, 2))
        .isInstanceOf(ApiException.Conflict.class);
  }

  @Test
  void addItem_rejectsNonPositiveQuantity() {
    assertThatThrownBy(() -> service.addItem(UUID.randomUUID(), UUID.randomUUID(), 0))
        .isInstanceOf(ApiException.BadRequest.class);
  }

  @Test
  void changeQuantity_checksStockAndUpdates() {
    UUID userId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    Cart cart = Cart.forUser(userId);
    cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 1);
    when(carts.findByUserId(userId)).thenReturn(Optional.of(cart));
    when(catalog.getProduct(productId))
        .thenReturn(
            new CatalogApi.ProductSnapshot(productId, "Keyboard", new BigDecimal("50.00"), 10));

    Cart updated = service.changeQuantity(userId, productId, 3);

    assertThat(updated.getItems().getFirst().getQuantity()).isEqualTo(3);
  }

  @Test
  void removeItem_removesLine() {
    UUID userId = UUID.randomUUID();
    UUID productId = UUID.randomUUID();
    Cart cart = Cart.forUser(userId);
    cart.addItem(productId, "Keyboard", new BigDecimal("50.00"), 1);
    when(carts.findByUserId(userId)).thenReturn(Optional.of(cart));

    Cart updated = service.removeItem(userId, productId);

    assertThat(updated.getItems()).isEmpty();
  }

  @Test
  void clear_whenCartMissing_doesNothing() {
    UUID userId = UUID.randomUUID();
    when(carts.findByUserId(userId)).thenReturn(Optional.empty());
    service.clear(userId);
  }
}
