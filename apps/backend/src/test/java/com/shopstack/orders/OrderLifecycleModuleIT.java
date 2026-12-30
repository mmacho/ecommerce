package com.shopstack.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.cancelorder.CancelOrderCommand;
import com.shopstack.orders.internal.application.cancelorder.CancelOrderCommandHandler;
import com.shopstack.orders.internal.application.getorder.GetOrderQuery;
import com.shopstack.orders.internal.application.getorder.GetOrderQueryHandler;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommand;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommandHandler;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.error.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@DisplayName("Order Lifecycle Module IT")
class OrderLifecycleModuleIT {

	@Autowired
	PlaceOrderCommandHandler placeOrder;

	@Autowired
	GetOrderQueryHandler getOrder;

	@Autowired
	CancelOrderCommandHandler cancelOrder;

	@MockitoBean
	CatalogApi catalogApi;

	@MockitoBean
	PaymentApi payments;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void getsOrderForOwnerAndRejectsOtherUser() {
		UUID owner = UUID.randomUUID();
		OrderResponse order = placeOrder(owner, "00000000-0000-7000-8000-000000000020");

		OrderResponse found = getOrder.handle(new GetOrderQuery(order.id(), owner, false));
		assertThat(found.id()).isEqualTo(order.id());

		assertThatThrownBy(() -> getOrder.handle(new GetOrderQuery(order.id(), UUID.randomUUID(), false)))
			.isInstanceOf(ApiException.Forbidden.class);
	}

	@Test
	void getUnknownOrderFails() {
		assertThatThrownBy(() -> getOrder.handle(new GetOrderQuery(UUID.randomUUID(), UUID.randomUUID(), true)))
			.isInstanceOf(ApiException.NotFound.class);
	}

	@Test
	void cancelsPendingOrder() {
		UUID owner = UUID.randomUUID();
		OrderResponse order = placeOrder(owner, "00000000-0000-7000-8000-000000000021");

		OrderResponse current = getOrder.handle(new GetOrderQuery(order.id(), owner, false));
		OrderResponse cancelled = cancelOrder
			.handle(new CancelOrderCommand(order.id(), current.version(), owner, false));

		assertThat(cancelled.status()).isEqualTo("CANCELLED");
	}

	@Test
	void cancelByOtherUserFailsWithoutMutation() {
		UUID owner = UUID.randomUUID();
		OrderResponse order = placeOrder(owner, "00000000-0000-7000-8000-000000000022");
		OrderResponse current = getOrder.handle(new GetOrderQuery(order.id(), owner, false));

		assertThatThrownBy(() -> cancelOrder
			.handle(new CancelOrderCommand(order.id(), current.version(), UUID.randomUUID(), false)))
			.isInstanceOf(ApiException.Forbidden.class);

		OrderResponse after = getOrder.handle(new GetOrderQuery(order.id(), owner, false));
		assertThat(after.status()).isEqualTo("PENDING_PAYMENT");
	}

	private OrderResponse placeOrder(UUID userId, String productIdRaw) {
		ensureUser(userId);
		UUID productId = UUID.fromString(productIdRaw);
		when(catalogApi.reserveStock(eq(productId), anyInt()))
			.thenReturn(new ProductSnapshot(productId, "Item", new BigDecimal("10.00"), 5));
		when(payments.createIntent(any(PaymentApi.CreatePaymentIntentCommand.class)))
			.thenAnswer(inv -> new PaymentApi.PaymentIntentView(UUID.randomUUID(),
					inv.getArgument(0, PaymentApi.CreatePaymentIntentCommand.class).orderId(), "PENDING",
					new BigDecimal("10.00"), "EUR", null, Instant.parse("2026-01-01T00:00:00Z"), 0L));

		return placeOrder.handle(new PlaceOrderCommand(userId, "buyer@test.dev", "idem-" + UUID.randomUUID(),
				List.of(new PlaceOrderCommand.Line(productId, 1))));
	}

	private void ensureUser(UUID userId) {
		jdbc.update(
				"insert into identity.users (id, email, password_hash, display_name, role, version, created_at, updated_at) values (?,?,?,?,?,?,now(),now()) on conflict (id) do nothing",
				userId, userId + "@test.dev", "hash", "Test User", "USER", 0L);
	}

}
