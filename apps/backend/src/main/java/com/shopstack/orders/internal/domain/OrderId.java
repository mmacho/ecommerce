package com.shopstack.orders.internal.domain;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public final class OrderId implements Serializable {

	@Serial
	private static final long serialVersionUID = 1L;

	private @Nullable UUID id;

	private @Nullable LocalDate partitionDate;

	public OrderId() {
	}

	public OrderId(UUID id, LocalDate partitionDate) {
		this.id = id;
		this.partitionDate = partitionDate;
	}

	public @Nullable UUID getId() {
		return this.id;
	}

	public @Nullable LocalDate getPartitionDate() {
		return this.partitionDate;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof OrderId other)) {
			return false;
		}
		return Objects.equals(this.id, other.id) && Objects.equals(this.partitionDate, other.partitionDate);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.id, this.partitionDate);
	}

}
