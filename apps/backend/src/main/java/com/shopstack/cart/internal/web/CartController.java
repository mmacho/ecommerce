package com.shopstack.cart.internal.web;

import com.shopstack.cart.internal.service.CartService;
import com.shopstack.cart.internal.web.dto.AddCartItemRequest;
import com.shopstack.cart.internal.web.dto.CartResponse;
import com.shopstack.cart.internal.web.dto.UpdateCartItemRequest;
import com.shopstack.shared.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cart")
class CartController {

  private final CartService carts;

  CartController(CartService carts) {
    this.carts = carts;
  }

  @GetMapping
  CartResponse get(@AuthenticationPrincipal Jwt jwt) {
    return CartResponse.from(carts.getCart(CurrentUser.from(jwt).id()));
  }

  @PostMapping("/items")
  CartResponse add(
      @Valid @RequestBody AddCartItemRequest request, @AuthenticationPrincipal Jwt jwt) {
    return CartResponse.from(
        carts.addItem(CurrentUser.from(jwt).id(), request.productId(), request.quantity()));
  }

  @PatchMapping("/items/{productId}")
  CartResponse changeQuantity(
      @PathVariable UUID productId,
      @Valid @RequestBody UpdateCartItemRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    return CartResponse.from(
        carts.changeQuantity(CurrentUser.from(jwt).id(), productId, request.quantity()));
  }

  @DeleteMapping("/items/{productId}")
  CartResponse remove(@PathVariable UUID productId, @AuthenticationPrincipal Jwt jwt) {
    return CartResponse.from(carts.removeItem(CurrentUser.from(jwt).id(), productId));
  }

  @DeleteMapping
  void clear(@AuthenticationPrincipal Jwt jwt) {
    carts.clear(CurrentUser.from(jwt).id());
  }
}
