package com.shopstack.cart.internal.service;

import com.shopstack.cart.internal.domain.Cart;
import com.shopstack.cart.internal.domain.CartRepository;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.shared.error.ApiException;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CartService {

  private final CartRepository carts;
  private final CatalogApi catalog;

  public CartService(CartRepository carts, CatalogApi catalog) {
    this.carts = carts;
    this.catalog = catalog;
  }

  public Cart getCart(UUID userId) {
    return carts.findByUserId(userId).orElseGet(() -> Cart.forUser(userId));
  }

  @Transactional
  public Cart addItem(UUID userId, UUID productId, int quantity) {
    if (quantity <= 0) {
      throw new ApiException.BadRequest("Quantity must be positive.");
    }
    CatalogApi.ProductSnapshot product = catalog.getProduct(productId);
    if (product.availableStock() < quantity) {
      throw new ApiException.Conflict(
          "Only %d units of '%s' are available"
              .formatted(product.availableStock(), product.name()));
    }
    Cart cart = carts.findByUserId(userId).orElseGet(() -> carts.save(Cart.forUser(userId)));
    cart.addItem(productId, product.name(), product.price(), quantity);
    return cart;
  }

  @Transactional
  public Cart changeQuantity(UUID userId, UUID productId, int quantity) {
    Cart cart = requireCart(userId);
    if (quantity > 0) {
      CatalogApi.ProductSnapshot product = catalog.getProduct(productId);
      if (product.availableStock() < quantity) {
        throw new ApiException.Conflict(
            "Only %d units of '%s' are available"
                .formatted(product.availableStock(), product.name()));
      }
    }
    cart.changeQuantity(productId, quantity);
    return cart;
  }

  @Transactional
  public Cart removeItem(UUID userId, UUID productId) {
    Cart cart = requireCart(userId);
    cart.removeItem(productId);
    return cart;
  }

  @Transactional
  public void clear(UUID userId) {
    carts.findByUserId(userId).ifPresent(Cart::clear);
  }

  private Cart requireCart(UUID userId) {
    return carts
        .findByUserId(userId)
        .orElseThrow(() -> new ApiException.NotFound("The cart is empty."));
  }
}
