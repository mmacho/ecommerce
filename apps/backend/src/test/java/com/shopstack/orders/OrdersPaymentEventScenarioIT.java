package com.shopstack.orders;

import static org.assertj.core.api.Assertions.assertThat;

import com.shopstack.TestcontainersConfiguration;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.orders.internal.domain.OrderStatus;
import com.shopstack.payments.events.PaymentFailedEvent;
import com.shopstack.payments.events.PaymentSucceededEvent;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.EnableScenarios;
import org.springframework.modulith.test.Scenario;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@EnableScenarios
@DisplayName("Orders Payment Event Scenario IT")
class OrdersPaymentEventScenarioIT {

	private static final UUID USER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000a1");

	private static final UUID ORDER_ID = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

	private static final UUID PAYMENT_ID = UUID.fromString("00000000-0000-0000-0000-0000000000c1");

	private static final LocalDate ORDER_PARTITION_DATE = LocalDate.of(2026, 1, 1);

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private OrderRepository orders;

	@Test
	void paymentSucceededEvent_marksOrderPaid_andIsIdempotent(Scenario scenario) {
		ensureUser(USER_ID);
		insertPendingOrder(ORDER_ID, USER_ID, "user-a@test.dev", "ORD-PAID-001", "49.90");

		scenario
			.publish(new PaymentSucceededEvent(PAYMENT_ID, ORDER_ID, USER_ID, "user-a@test.dev",
					new BigDecimal("49.90"), Instant.parse("2026-12-27T10:00:00Z")))
			.andWaitForStateChange(() -> orders.findWithItemsById(ORDER_ID).orElseThrow().getStatus(),
					status -> status == OrderStatus.PAID)
			.andVerify(status -> assertThat(status).isEqualTo(OrderStatus.PAID));

		// idempotency: same event again keeps state PAID (no error, no regression)
		scenario
			.publish(new PaymentSucceededEvent(PAYMENT_ID, ORDER_ID, USER_ID, "user-a@test.dev",
					new BigDecimal("49.90"), Instant.parse("2026-12-27T10:00:01Z")))
			.andWaitForStateChange(() -> orders.findWithItemsById(ORDER_ID).orElseThrow().getStatus(),
					status -> status == OrderStatus.PAID)
			.andVerify(status -> assertThat(status).isEqualTo(OrderStatus.PAID));
	}

	@Test
	void paymentFailedEvent_marksOrderPaymentFailed(Scenario scenario) {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-0000000000b2");
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-0000000000c2");
		ensureUser(USER_ID);
		insertPendingOrder(orderId, USER_ID, "user-a@test.dev", "ORD-FAIL-001", "19.90");

		scenario
			.publish(new PaymentFailedEvent(paymentId, orderId, USER_ID, "user-a@test.dev", new BigDecimal("19.90"),
					"DECLINED", Instant.parse("2026-12-27T10:05:00Z")))
			.andWaitForStateChange(() -> orders.findWithItemsById(orderId).orElseThrow().getStatus(),
					status -> status == OrderStatus.PAYMENT_FAILED)
			.andVerify(status -> assertThat(status).isEqualTo(OrderStatus.PAYMENT_FAILED));
	}

	private void ensureUser(UUID id) {
		jdbc.update(
				"""
						insert into identity.users (id, email, password_hash, display_name, role, version, created_at, updated_at)
						values (?, ?, ?, ?, ?, 0, ?, ?)
						on conflict (id) do nothing
						""",
				id, id + "@test.dev", "{noop}pw", "User " + id, "CUSTOMER",
				Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")),
				Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));
	}

	private void insertPendingOrder(UUID orderId, UUID userId, String email, String idempotencyKey, String total) {
		jdbc.update("delete from orders.order_items where order_id = ?", orderId);
		jdbc.update("delete from orders.orders where id = ?", orderId);
		jdbc.update(
				"""
						insert into orders.orders (id, partition_date, user_id, customer_email, status, total, idempotency_key, created_at, updated_at, version)
						values (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
						""",
				orderId, Date.valueOf(ORDER_PARTITION_DATE), userId, email, "PENDING_PAYMENT", new BigDecimal(total),
				idempotencyKey, Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")),
				Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));
	}

}
