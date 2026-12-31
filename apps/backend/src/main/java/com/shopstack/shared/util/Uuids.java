package com.shopstack.shared.util;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * UUID helpers for ShopStack.
 *
 * <p>
 * Uses UUIDv7 (RFC 9562) for new identifiers: time-ordered (millisecond Unix timestamp)
 * with random bits, which keeps B-tree indexes locality-friendly compared to random
 * UUIDv4.
 */
public final class Uuids {

	private static final SecureRandom RANDOM = new SecureRandom();

	private Uuids() {
	}

	public static UUID v7() {
		long unixMs = System.currentTimeMillis() & 0xFFFFFFFFFFFFL;
		int randA = RANDOM.nextInt(1 << 12);
		long msb = (unixMs << 16) | 0x7000L | (randA & 0xFFFL);

		long randB = RANDOM.nextLong();
		long lsb = (randB & 0x3FFFFFFFFFFFFFFFL) | Long.MIN_VALUE; // variant 10xx

		return new UUID(msb, lsb);
	}

	public static boolean isVersion7(UUID uuid) {
		return uuid != null && uuid.version() == 7;
	}

	/**
	 * Extracts the UTC partition date from a UUIDv7 id.
	 * @param id UUIDv7 identifier
	 * @return UTC date component of the UUIDv7 timestamp
	 * @throws IllegalArgumentException when id is null or not a UUIDv7
	 */
	public static LocalDate partitionDateUtc(UUID id) {
		if (!isVersion7(id)) {
			throw new IllegalArgumentException("Expected UUIDv7 id but got: " + id);
		}
		long unixMs = id.getMostSignificantBits() >>> 16;
		return Instant.ofEpochMilli(unixMs).atZone(ZoneOffset.UTC).toLocalDate();
	}

	/**
	 * Best-effort partition date for lookups. For non-v7 IDs (legacy PoC data) returns
	 * null so callers can use a controlled cross-partition fallback.
	 */
	public static @Nullable LocalDate partitionDateUtcOrNull(UUID id) {
		if (!isVersion7(id)) {
			return null;
		}
		long unixMs = id.getMostSignificantBits() >>> 16;
		return Instant.ofEpochMilli(unixMs).atZone(ZoneOffset.UTC).toLocalDate();
	}

}
