package com.shopstack.shared.util;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Uuids")
class UuidsTest {

	@Test
	void v7_generatesVersion7Variant2Uuid() {
		UUID id = Uuids.v7();

		assertThat(id.version()).isEqualTo(7);
		assertThat(id.variant()).isEqualTo(2);
	}

	@Test
	void v7_isTimeOrderedByTimestamp() {
		UUID first = Uuids.v7();
		UUID second = Uuids.v7();

		long firstMs = first.getMostSignificantBits() >>> 16;
		long secondMs = second.getMostSignificantBits() >>> 16;

		assertThat(secondMs).isGreaterThanOrEqualTo(firstMs);
	}

}
