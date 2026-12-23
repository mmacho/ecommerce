package com.shopstack.orders.internal.web;

import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.service.OrderService;
import com.shopstack.orders.internal.web.dto.OrderResponse;
import com.shopstack.orders.internal.web.dto.PlaceOrderRequest;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.PageResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
class OrderController {

  private final OrderService orders;

  OrderController(OrderService orders) {
    this.orders = orders;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  OrderResponse place(
      @RequestHeader("Idempotency-Key") String idempotencyKey,
      @Valid @RequestBody PlaceOrderRequest request,
      @AuthenticationPrincipal Jwt jwt) {
    CurrentUser user = CurrentUser.from(jwt);
    Order order =
        orders.placeOrder(
            user.id(),
            user.email(),
            idempotencyKey,
            request.items().stream()
                .map(item -> new OrderService.Line(item.productId(), item.quantity()))
                .toList());
    return OrderResponse.from(order);
  }

  @GetMapping
  PageResponse<OrderResponse> list(
      @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
          Pageable pageable,
      @AuthenticationPrincipal Jwt jwt) {
    CurrentUser user = CurrentUser.from(jwt);
    return PageResponse.from(orders.listOrders(user.id(), pageable).map(OrderResponse::from));
  }

  @GetMapping("/{id}")
  OrderResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    CurrentUser user = CurrentUser.from(jwt);
    return OrderResponse.from(orders.getOrder(id, user.id(), user.isAdmin()));
  }

  @PostMapping("/{id}/cancel")
  OrderResponse cancel(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
    CurrentUser user = CurrentUser.from(jwt);
    return OrderResponse.from(orders.cancel(id, user.id(), user.isAdmin()));
  }
}
