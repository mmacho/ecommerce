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
import com.shopstack.orders.internal.application.listorders.ListOrdersQuery;
import com.shopstack.orders.internal.application.listorders.ListOrdersQueryHandler;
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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@DisplayName("Order Placement Module IT")
class OrderPlacementModuleIT {

	@Autowired
	PlaceOrderCommandHandler placeOrder;

	@Autowired
	ListOrdersQueryHandler listOrders;

	@MockitoBean
	CatalogApi catalogApi;

	@MockitoBean
	PaymentApi payments;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void placesOrderAndListsIt() {
		UUID userId = UUID.randomUUID();
		ensureUser(userId);
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000010");

		when(catalogApi.reserveStock(eq(productId), anyInt()))
			.thenReturn(new ProductSnapshot(productId, "Keyboard", new BigDecimal("99.90"), 8));
		when(payments.createIntent(any(PaymentApi.CreatePaymentIntentCommand.class)))
			.thenAnswer(inv -> new PaymentApi.PaymentIntentView(UUID.randomUUID(),
					inv.getArgument(0, PaymentApi.CreatePaymentIntentCommand.class).orderId(), "PENDING",
					new BigDecimal("99.90"), "EUR", null, Instant.parse("2026-01-01T00:00:00Z"), 0L));

		OrderResponse order = placeOrder.handle(new PlaceOrderCommand(userId, "buyer@test.dev",
				"idem-" + UUID.randomUUID(), List.of(new PlaceOrderCommand.Line(productId, 1))));

		assertThat(order.status()).isEqualTo("PENDING_PAYMENT");
		assertThat(order.total()).isEqualByComparingTo("99.90");

		Page<OrderResponse> page = listOrders.handle(new ListOrdersQuery(userId, PageRequest.of(0, 10)));
		assertThat(page.getContent()).extracting(OrderResponse::id).contains(order.id());
		OrderResponse listed = page.getContent()
			.stream()
			.filter(o -> o.id().equals(order.id()))
			.findFirst()
			.orElseThrow();
		assertThat(listed.items()).hasSize(1);
		assertThat(listed.items().get(0).productId()).isEqualTo(productId);
	}

	@Test
	void replaysIdempotentOrderAndRejectsKeyReuseByAnotherUser() {
		UUID userId = UUID.randomUUID();
		UUID otherUser = UUID.randomUUID();
		ensureUser(userId);
		ensureUser(otherUser);
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000011");
		String idemKey = "idem-" + UUID.randomUUID();

		when(catalogApi.reserveStock(eq(productId), anyInt()))
			.thenReturn(new ProductSnapshot(productId, "Mouse", new BigDecimal("25.00"), 5));
		when(payments.createIntent(any(PaymentApi.CreatePaymentIntentCommand.class)))
			.thenAnswer(inv -> new PaymentApi.PaymentIntentView(UUID.randomUUID(),
					inv.getArgument(0, PaymentApi.CreatePaymentIntentCommand.class).orderId(), "PENDING",
					new BigDecimal("25.00"), "EUR", null, Instant.parse("2026-01-01T00:00:00Z"), 0L));

		PlaceOrderCommand command = new PlaceOrderCommand(userId, "buyer@test.dev", idemKey,
				List.of(new PlaceOrderCommand.Line(productId, 1)));

		OrderResponse first = placeOrder.handle(command);
		OrderResponse replay = placeOrder.handle(command);

		assertThat(replay.id()).isEqualTo(first.id());

		assertThatThrownBy(() -> placeOrder.handle(new PlaceOrderCommand(otherUser, "other@test.dev", idemKey,
				List.of(new PlaceOrderCommand.Line(productId, 1)))))
			.isInstanceOf(ApiException.Conflict.class);
	}

	private void ensureUser(UUID userId) {
		jdbc.update(
				"insert into identity.users (id, email, password_hash, display_name, role, version, created_at, updated_at) values (?,?,?,?,?,?,now(),now()) on conflict (id) do nothing",
				userId, userId + "@test.dev", "hash", "Test User", "USER", 0L);
	}

}
