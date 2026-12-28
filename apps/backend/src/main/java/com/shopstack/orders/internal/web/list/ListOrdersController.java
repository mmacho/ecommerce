package com.shopstack.orders.internal.web.list;

import com.shopstack.shared.web.ApiPaths;
import com.shopstack.orders.internal.application.listorders.ListOrdersQuery;
import com.shopstack.orders.internal.application.listorders.ListOrdersQueryHandler;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.shared.security.CurrentUser;
import com.shopstack.shared.web.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.ORDERS)
@RequiredArgsConstructor
@Tag(name = "Orders", description = "Order operations")
public class ListOrdersController {

	private final ListOrdersQueryHandler handler;

	@GetMapping
	@Operation(summary = "List orders", description = "Lists orders for the authenticated user.",
			operationId = "listOrders")
	@SecurityRequirement(name = "bearer-jwt")
	ResponseEntity<PageResponse<OrderResponse>> list(@ParameterObject @PageableDefault(size = 10, sort = "createdAt",
			direction = Sort.Direction.DESC) Pageable pageable, @AuthenticationPrincipal Jwt jwt) {
		CurrentUser user = CurrentUser.from(jwt);
		return ResponseEntity.ok(PageResponse.from(handler.handle(new ListOrdersQuery(user.id(), pageable))));
	}

}
