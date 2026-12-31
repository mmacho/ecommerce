package com.shopstack.orders.internal.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("OrderId")
class OrderIdTest {

	@Test
	void equalsAndHashCode_useIdAndPartitionDate() {
		UUID id = UUID.fromString("00000000-0000-7000-8000-000000000001");
		LocalDate date = LocalDate.of(2026, 4, 1);
		OrderId a = new OrderId(id, date);
		OrderId b = new OrderId(id, date);
		OrderId differentDate = new OrderId(id, date.plusMonths(1));
		OrderId differentId = new OrderId(UUID.fromString("00000000-0000-7000-8000-000000000002"), date);

		assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
		assertThat(a).isNotEqualTo(differentDate);
		assertThat(a).isNotEqualTo(differentId);
		assertThat(a).isNotEqualTo(null);
		assertThat(a).isNotEqualTo("other");
		assertThat(a.getId()).isEqualTo(id);
		assertThat(a.getPartitionDate()).isEqualTo(date);
	}

	@Test
	void noArgConstructor_leavesNullableFieldsUnset() {
		OrderId id = new OrderId();

		assertThat(id.getId()).isNull();
		assertThat(id.getPartitionDate()).isNull();
	}

}
