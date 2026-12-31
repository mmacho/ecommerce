package com.shopstack.shared.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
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

	@Test
	void partitionDateUtc_extractsUtcDateFromUuidV7() {
		long unixMs = Instant.parse("2026-04-15T23:59:59.999Z").toEpochMilli();
		UUID id = uuidV7(unixMs);

		assertThat(Uuids.partitionDateUtc(id)).isEqualTo(LocalDate.of(2026, 4, 15));
	}

	@Test
	void partitionDateUtcOrNull_returnsNullForNonV7() {
		UUID legacy = UUID.nameUUIDFromBytes("legacy".getBytes());

		assertThat(Uuids.isVersion7(legacy)).isFalse();
		assertThat(Uuids.partitionDateUtcOrNull(legacy)).isNull();
		assertThatThrownBy(() -> Uuids.partitionDateUtc(legacy)).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("UUIDv7");
	}

	@Test
	void partitionDateUtcOrNull_returnsDateForV7() {
		UUID id = Uuids.v7();

		assertThat(Uuids.partitionDateUtcOrNull(id)).isEqualTo(Instant.now().atZone(ZoneOffset.UTC).toLocalDate());
	}

	@Test
	void partitionDateUtcOrNull_returnsNullForNull() {
		assertThat(Uuids.isVersion7(null)).isFalse();
		assertThat(Uuids.partitionDateUtcOrNull(null)).isNull();
		assertThatThrownBy(() -> Uuids.partitionDateUtc(null)).isInstanceOf(IllegalArgumentException.class);
	}

	private static UUID uuidV7(long unixMs) {
		long msb = ((unixMs & 0xFFFFFFFFFFFFL) << 16) | 0x7000L;
		long lsb = (0x2L << 62) | 0x01L;
		return new UUID(msb, lsb);
	}

}
