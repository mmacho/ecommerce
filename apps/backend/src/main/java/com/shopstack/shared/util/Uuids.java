package com.shopstack.shared.util;

import java.security.SecureRandom;
import java.util.UUID;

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

}
