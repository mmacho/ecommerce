package com.shopstack.shared.web;

import com.shopstack.shared.error.ApiException;

/**
 * HTTP ETag helpers (RFC 9110) for optimistic concurrency via If-Match.
 */
public final class Etags {

	private Etags() {
	}

	public static String fromVersion(long version) {
		return "\"" + version + "\"";
	}

	public static long parseIfMatch(String ifMatch) {
		String value = requireIfMatch(ifMatch);
		String raw = unwrapStrongEtag(value);
		return parseVersion(raw);
	}

	private static String requireIfMatch(String ifMatch) {
		if (ifMatch == null || ifMatch.isBlank()) {
			throw new ApiException.PreconditionRequired("Missing required If-Match header.");
		}
		return ifMatch.trim();
	}

	private static String unwrapStrongEtag(String value) {
		if ("*".equals(value)) {
			throw new ApiException.BadRequest("If-Match '*' is not supported for this resource.");
		}
		if (value.startsWith("W/")) {
			throw new ApiException.BadRequest("Weak If-Match ETag is not supported.");
		}
		if (value.length() < 2 || value.charAt(0) != '"' || value.charAt(value.length() - 1) != '"') {
			throw new ApiException.BadRequest("Malformed If-Match header.");
		}
		return value.substring(1, value.length() - 1);
	}

	private static long parseVersion(String raw) {
		try {
			long version = Long.parseLong(raw);
			if (version < 0) {
				throw new ApiException.BadRequest("Malformed If-Match header.");
			}
			return version;
		}
		catch (NumberFormatException ex) {
			throw new ApiException.BadRequest("Malformed If-Match header.");
		}
	}

}
