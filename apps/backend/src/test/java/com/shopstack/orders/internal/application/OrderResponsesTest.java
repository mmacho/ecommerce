package com.shopstack.orders.internal.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;
import com.shopstack.orders.internal.domain.OrderStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Order responses")
class OrderResponsesTest {

	@Test
	@DisplayName("maps order and lines with null version as zero")
	void from_mapsOrder() {
		Order order = mock(Order.class);
		OrderItem item = mock(OrderItem.class);
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000002");
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000003");
		Instant createdAt = Instant.parse("2026-01-01T00:00:00Z");
		when(order.getId()).thenReturn(orderId);
		when(order.getStatus()).thenReturn(OrderStatus.PENDING_PAYMENT);
		when(order.getTotal()).thenReturn(new BigDecimal("25.00"));
		when(order.getPaymentIntentId()).thenReturn(paymentId);
		when(order.getFailureReason()).thenReturn(null);
		when(order.getCreatedAt()).thenReturn(createdAt);
		when(order.getVersion()).thenReturn(null);
		when(order.getItems()).thenReturn(List.of(item));
		when(item.getProductId()).thenReturn(productId);
		when(item.getProductName()).thenReturn("Keyboard");
		when(item.getQuantity()).thenReturn(2);
		when(item.getUnitPrice()).thenReturn(new BigDecimal("12.50"));
		when(item.subtotal()).thenReturn(new BigDecimal("25.00"));

		OrderResponse response = OrderResponses.from(order);

		assertThat(response.id()).isEqualTo(orderId);
		assertThat(response.status()).isEqualTo("PENDING_PAYMENT");
		assertThat(response.total()).isEqualByComparingTo("25.00");
		assertThat(response.paymentIntentId()).isEqualTo(paymentId);
		assertThat(response.failureReason()).isNull();
		assertThat(response.createdAt()).isEqualTo(createdAt);
		assertThat(response.version()).isZero();
		assertThat(response.items()).hasSize(1);
		OrderResponse.Line line = response.items().get(0);
		assertThat(line.productId()).isEqualTo(productId);
		assertThat(line.productName()).isEqualTo("Keyboard");
		assertThat(line.quantity()).isEqualTo(2);
		assertThat(line.unitPrice()).isEqualByComparingTo("12.50");
		assertThat(line.subtotal()).isEqualByComparingTo("25.00");
	}

	@Test
	@DisplayName("maps version when present")
	void from_withVersion_mapsVersion() {
		Order order = mock(Order.class);
		when(order.getId()).thenReturn(UUID.randomUUID());
		when(order.getStatus()).thenReturn(OrderStatus.PAID);
		when(order.getTotal()).thenReturn(BigDecimal.ONE);
		when(order.getPaymentIntentId()).thenReturn(null);
		when(order.getFailureReason()).thenReturn("none");
		when(order.getCreatedAt()).thenReturn(Instant.parse("2026-01-01T00:00:00Z"));
		when(order.getVersion()).thenReturn(7L);
		when(order.getItems()).thenReturn(List.of());

		OrderResponse response = OrderResponses.from(order);

		assertThat(response.version()).isEqualTo(7L);
		assertThat(response.failureReason()).isEqualTo("none");
	}

}
