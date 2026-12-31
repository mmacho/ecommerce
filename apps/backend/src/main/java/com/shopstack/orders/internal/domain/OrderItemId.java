package com.shopstack.orders.internal.domain;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public final class OrderItemId implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private @Nullable UUID id;

	private @Nullable LocalDate orderPartitionDate;

	public OrderItemId() {
	}

	public OrderItemId(UUID id, LocalDate orderPartitionDate) {
		this.id = id;
		this.orderPartitionDate = orderPartitionDate;
	}

	public @Nullable UUID getId() {
		return this.id;
	}

	public @Nullable LocalDate getOrderPartitionDate() {
		return this.orderPartitionDate;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof OrderItemId other)) {
			return false;
		}
		return Objects.equals(this.id, other.id) && Objects.equals(this.orderPartitionDate, other.orderPartitionDate);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.id, this.orderPartitionDate);
	}

}
