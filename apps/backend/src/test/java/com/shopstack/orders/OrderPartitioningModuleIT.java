package com.shopstack.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.shopstack.ModuleTestAuditConfig;
import com.shopstack.TestcontainersConfiguration;
import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.catalog.api.ProductSnapshot;
import com.shopstack.orders.internal.application.OrderAccess;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommand;
import com.shopstack.orders.internal.application.placeorder.PlaceOrderCommandHandler;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.util.Uuids;
import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ApplicationModuleTest
@Import({ TestcontainersConfiguration.class, ModuleTestAuditConfig.class })
@ActiveProfiles("test")
@DisplayName("Order Partitioning Module IT")
class OrderPartitioningModuleIT {

	@Autowired
	PlaceOrderCommandHandler placeOrder;

	@Autowired
	OrderRepository repository;

	@Autowired
	JdbcTemplate jdbc;

	@MockitoBean
	CatalogApi catalogApi;

	@MockitoBean
	PaymentApi payments;

	@Test
	void placesOrderInMonthlyPartition_andLookupUsesUuidV7PartitionDate() {
		UUID userId = UUID.randomUUID();
		ensureUser(userId);
		UUID productId = UUID.fromString("00000000-0000-7000-8000-000000000010");

		when(catalogApi.reserveStock(eq(productId), anyInt()))
			.thenReturn(new ProductSnapshot(productId, "Keyboard", new BigDecimal("99.90"), 8));
		when(payments.createIntent(any(PaymentApi.CreatePaymentIntentCommand.class)))
			.thenAnswer(inv -> new PaymentApi.PaymentIntentView(UUID.randomUUID(),
					inv.getArgument(0, PaymentApi.CreatePaymentIntentCommand.class).orderId(), "PENDING",
					new BigDecimal("99.90"), "EUR", null, Instant.parse("2026-01-01T00:00:00Z"), 0L));

		OrderResponse response = placeOrder.handle(new PlaceOrderCommand(userId, "buyer@test.dev",
				"idem-part-" + UUID.randomUUID(), List.of(new PlaceOrderCommand.Line(productId, 1))));

		LocalDate expectedPartitionDate = Uuids.partitionDateUtc(response.id());
		assertThat(expectedPartitionDate).isNotNull();

		LocalDate storedPartitionDate = jdbc.queryForObject("select partition_date from orders.orders where id = ?",
				LocalDate.class, response.id());
		assertThat(storedPartitionDate).isEqualTo(expectedPartitionDate);

		String partitionTable = jdbc.queryForObject("select tableoid::regclass::text from orders.orders where id = ?",
				String.class, response.id());
		String expectedPartition = "orders.orders_y%sm%s".formatted(expectedPartitionDate.getYear(),
				String.format("%02d", expectedPartitionDate.getMonthValue()));
		assertThat(partitionTable).isEqualTo(expectedPartition);

		Order byComposite = repository.findWithItemsByIdAndPartitionDate(response.id(), expectedPartitionDate)
			.orElseThrow();
		assertThat(byComposite.getPartitionDate()).isEqualTo(expectedPartitionDate);
		assertThat(byComposite.getItems()).hasSize(1);

		Order byAccess = OrderAccess.findById(repository, response.id()).orElseThrow();
		assertThat(byAccess.getId()).isEqualTo(response.id());
	}

	@Test
	void legacyNonV7OrderIdFallsBackToCrossPartitionLookup() {
		UUID userId = UUID.randomUUID();
		ensureUser(userId);
		UUID legacyOrderId = UUID.fromString("00000000-0000-0000-0000-000000000099");
		LocalDate partitionDate = LocalDate.of(2026, 1, 1);

		jdbc.update("delete from orders.order_items where order_id = ?", legacyOrderId);
		jdbc.update("delete from orders.orders where id = ?", legacyOrderId);
		jdbc.update(
				"""
						insert into orders.orders (id, partition_date, user_id, customer_email, status, total, idempotency_key, created_at, updated_at, version)
						values (?, ?, ?, ?, 'PENDING_PAYMENT', 10.00, ?, ?, ?, 0)
						""",
				legacyOrderId, Date.valueOf(partitionDate), userId, "legacy@test.dev", "legacy-" + legacyOrderId,
				Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")),
				Timestamp.from(Instant.parse("2026-01-01T00:00:00Z")));

		assertThat(Uuids.partitionDateUtcOrNull(legacyOrderId)).isNull();
		Order found = OrderAccess.findById(repository, legacyOrderId).orElseThrow();
		assertThat(found.getId()).isEqualTo(legacyOrderId);
		assertThat(found.getPartitionDate()).isEqualTo(partitionDate);
	}

	private void ensureUser(UUID userId) {
		jdbc.update(
				"insert into identity.users (id, email, password_hash, display_name, role, version, created_at, updated_at) values (?,?,?,?,?,?,now(),now()) on conflict (id) do nothing",
				userId, userId + "@test.dev", "hash", "Test User", "USER", 0L);
	}

}
