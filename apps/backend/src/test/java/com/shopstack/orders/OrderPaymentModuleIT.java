package com.shopstack.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.getorder.GetOrderQuery;
import com.shopstack.orders.internal.application.getorder.GetOrderQueryHandler;
import com.shopstack.orders.internal.application.orderpayment.MarkOrderPaidCommand;
import com.shopstack.orders.internal.application.orderpayment.MarkOrderPaymentFailedCommand;
import com.shopstack.orders.internal.application.orderpayment.OrderPaymentCommandHandler;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommand;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommandHandler;
import com.shopstack.payments.api.PaymentApi;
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
@DisplayName("Order Payment Module IT")
class OrderPaymentModuleIT {

	@Autowired
	PlaceOrderCommandHandler placeOrder;

	@Autowired
	OrderPaymentCommandHandler orderPayment;

	@Autowired
	GetOrderQueryHandler getOrder;

	@MockitoBean
	CatalogApi catalogApi;

	@MockitoBean
	PaymentApi payments;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void marksOrderPaid() {
		UUID owner = UUID.randomUUID();
		OrderResponse order = placeOrder(owner, "00000000-0000-7000-8000-000000000030");

		orderPayment.handle(new MarkOrderPaidCommand(UUID.randomUUID(), order.id(), owner, "buyer@test.dev",
				new BigDecimal("10.00"), Instant.parse("2026-01-01T00:00:00Z")));

		OrderResponse paid = getOrder.handle(new GetOrderQuery(order.id(), owner, false));
		assertThat(paid.status()).isEqualTo("PAID");
	}

	@Test
	void marksOrderPaymentFailedAndReleasesStock() {
		UUID owner = UUID.randomUUID();
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000031");
		OrderResponse order = placeOrder(owner, productId.toString());

		orderPayment.handle(new MarkOrderPaymentFailedCommand(UUID.randomUUID(), order.id(), owner, "buyer@test.dev",
				new BigDecimal("10.00"), "declined", Instant.parse("2026-01-01T00:00:00Z")));

		OrderResponse failed = getOrder.handle(new GetOrderQuery(order.id(), owner, false));
		assertThat(failed.status()).isEqualTo("PAYMENT_FAILED");
		verify(catalogApi).releaseStock(productId, 1);
	}

	@Test
	void ignoresUnknownOrderPaymentEvent() {
		assertThatCode(() -> orderPayment.handle(new MarkOrderPaidCommand(UUID.randomUUID(), UUID.randomUUID(),
				UUID.randomUUID(), "buyer@test.dev", new BigDecimal("10.00"), Instant.parse("2026-01-01T00:00:00Z"))))
			.doesNotThrowAnyException();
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
