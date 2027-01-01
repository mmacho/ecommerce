package com.shopstack.orders.internal.application.cancelorder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.catalog.api.CatalogApi;
import com.shopstack.orders.internal.application.OrderAccess;
import com.shopstack.orders.internal.application.OrderResponse;
import com.shopstack.orders.internal.application.OrderResponses;
import com.shopstack.orders.internal.domain.Order;
import com.shopstack.orders.internal.domain.OrderItem;
import com.shopstack.orders.internal.domain.OrderRepository;
import com.shopstack.payments.api.PaymentApi;
import com.shopstack.shared.error.ApiException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("Cancel order")
class CancelOrderTest {

	@Mock
	private OrderRepository repository;

	@Mock
	private CatalogApi catalog;

	@Mock
	private PaymentApi payments;

	@InjectMocks
	private CancelOrder useCase;

	@Test
	@DisplayName("cancels order, cancels payment and releases stock")
	void handle_cancelsAndReleases() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID requester = UUID.fromString("00000000-0000-0000-0000-000000000002");
		UUID paymentId = UUID.fromString("00000000-0000-0000-0000-000000000003");
		UUID productId = UUID.fromString("00000000-0000-0000-0000-000000000004");
		Order order = mock(Order.class);
		OrderItem item = mock(OrderItem.class);
		OrderResponse response = mock(OrderResponse.class);
		when(order.getVersion()).thenReturn(1L);
		when(order.getPaymentIntentId()).thenReturn(paymentId);
		when(order.getItems()).thenReturn(List.of(item));
		when(item.getProductId()).thenReturn(productId);
		when(item.getQuantity()).thenReturn(2);
		try (MockedStatic<OrderAccess> access = Mockito.mockStatic(OrderAccess.class);
				MockedStatic<OrderResponses> responses = Mockito.mockStatic(OrderResponses.class)) {
			access.when(() -> OrderAccess.findForRequester(repository, orderId, requester, false)).thenReturn(order);
			responses.when(() -> OrderResponses.from(order)).thenReturn(response);

			OrderResponse result = useCase.handle(new CancelOrderCommand(orderId, 1L, requester, false));

			assertThat(result).isSameAs(response);
			verify(order).cancel();
			verify(payments).cancelIntent(paymentId);
			verify(catalog).releaseStock(productId, 2);
		}
	}

	@Test
	@DisplayName("cancels order without payment and without items")
	void handle_noPaymentNoItems_onlyCancels() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID requester = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Order order = mock(Order.class);
		OrderResponse response = mock(OrderResponse.class);
		when(order.getVersion()).thenReturn(0L);
		when(order.getPaymentIntentId()).thenReturn(null);
		when(order.getItems()).thenReturn(List.of());
		try (MockedStatic<OrderAccess> access = Mockito.mockStatic(OrderAccess.class);
				MockedStatic<OrderResponses> responses = Mockito.mockStatic(OrderResponses.class)) {
			access.when(() -> OrderAccess.findForRequester(repository, orderId, requester, true)).thenReturn(order);
			responses.when(() -> OrderResponses.from(order)).thenReturn(response);

			OrderResponse result = useCase.handle(new CancelOrderCommand(orderId, 0L, requester, true));

			assertThat(result).isSameAs(response);
			verify(order).cancel();
			verify(payments, never()).cancelIntent(ArgumentMatchers.any());
			verify(catalog, never()).releaseStock(ArgumentMatchers.any(), ArgumentMatchers.anyInt());
		}
	}

	@Test
	@DisplayName("rejects version mismatch")
	void handle_versionMismatch_throws() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID requester = UUID.fromString("00000000-0000-0000-0000-000000000002");
		Order order = mock(Order.class);
		when(order.getVersion()).thenReturn(2L);
		try (MockedStatic<OrderAccess> access = Mockito.mockStatic(OrderAccess.class)) {
			access.when(() -> OrderAccess.findForRequester(repository, orderId, requester, false)).thenReturn(order);

			assertThatThrownBy(() -> useCase.handle(new CancelOrderCommand(orderId, 1L, requester, false)))
				.isInstanceOf(ApiException.PreconditionFailed.class);
			verify(order, never()).cancel();
			verify(payments, never()).cancelIntent(ArgumentMatchers.any());
		}
	}

	@Test
	@DisplayName("rejects other user's order without mutation or existence leak")
	void handle_otherUser_throwsNotFoundWithoutMutation() {
		UUID orderId = UUID.fromString("00000000-0000-0000-0000-000000000001");
		UUID requester = UUID.fromString("00000000-0000-0000-0000-000000000003");
		try (MockedStatic<OrderAccess> access = Mockito.mockStatic(OrderAccess.class)) {
			access.when(() -> OrderAccess.findForRequester(repository, orderId, requester, false))
				.thenThrow(new ApiException.NotFound("Order %s not found".formatted(orderId)));

			assertThatThrownBy(() -> useCase.handle(new CancelOrderCommand(orderId, 1L, requester, false)))
				.isInstanceOf(ApiException.NotFound.class);
			verify(payments, never()).cancelIntent(ArgumentMatchers.any());
			verify(catalog, never()).releaseStock(ArgumentMatchers.any(), ArgumentMatchers.anyInt());
		}
	}

}
