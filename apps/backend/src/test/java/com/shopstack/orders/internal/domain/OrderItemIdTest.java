package com.shopstack.orders.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("OrderItemId")
class OrderItemIdTest {

	@Test
	void equalsAndHashCode_useIdAndOrderPartitionDate() {
		UUID id = UUID.fromString("00000000-0000-7000-8000-000000000011");
		LocalDate date = LocalDate.of(2026, 4, 1);
		OrderItemId a = new OrderItemId(id, date);
		OrderItemId b = new OrderItemId(id, date);
		OrderItemId differentDate = new OrderItemId(id, date.plusMonths(1));
		OrderItemId differentId = new OrderItemId(UUID.fromString("00000000-0000-7000-8000-000000000012"), date);

		assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
		assertThat(a).isNotEqualTo(differentDate);
		assertThat(a).isNotEqualTo(differentId);
		assertThat(a).isNotEqualTo(null);
		assertThat(a).isNotEqualTo("other");
		assertThat(a.getId()).isEqualTo(id);
		assertThat(a.getOrderPartitionDate()).isEqualTo(date);
	}

	@Test
	void noArgConstructor_leavesNullableFieldsUnset() {
		OrderItemId id = new OrderItemId();

		assertThat(id.getId()).isNull();
		assertThat(id.getOrderPartitionDate()).isNull();
	}

}
