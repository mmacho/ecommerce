package com.shopstack.shared.security;

import java.util.UUID;

/** Well-known IDs used by the system (non-human actors). */
public final class SystemActors {

	/** Fixed UUIDv7 (timestamp 0) reserved for system actions. */
	public static final UUID SYSTEM_USER_ID = UUID.fromString("00000000-0000-7000-8000-000000000000");

	private SystemActors() {
	}

}
