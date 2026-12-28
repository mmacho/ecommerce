package com.shopstack.shared.error;

import org.springframework.http.HttpStatus;

/**
 * Base type for expected, mapped-to-HTTP business errors.
 *
 * <p>
 * Sealed so the set of transport-level errors stays small and explicit. Every subtype
 * carries a stable machine-readable {@code code} that clients may branch on.
 */
public abstract sealed class ApiException extends RuntimeException permits ApiException.NotFound, ApiException.Conflict,
		ApiException.BadRequest, ApiException.Forbidden, ApiException.Unauthorized, ApiException.TooManyRequests,
		ApiException.PreconditionRequired, ApiException.PreconditionFailed {

	private final HttpStatus status;

	private final String code;

	private final String title;

	protected ApiException(HttpStatus status, String code, String title, String detail) {
		super(detail);
		this.status = status;
		this.code = code;
		this.title = title;
	}

	public HttpStatus status() {
		return status;
	}

	public String code() {
		return code;
	}

	public String title() {
		return title;
	}

	public static final class NotFound extends ApiException {

		public NotFound(String detail) {
			super(HttpStatus.NOT_FOUND, "resource-not-found", "Resource not found", detail);
		}

	}

	public static final class Conflict extends ApiException {

		public Conflict(String detail) {
			super(HttpStatus.CONFLICT, "conflict", "Conflict", detail);
		}

	}

	public static final class BadRequest extends ApiException {

		public BadRequest(String detail) {
			super(HttpStatus.BAD_REQUEST, "bad-request", "Bad request", detail);
		}

	}

	public static final class Forbidden extends ApiException {

		public Forbidden(String detail) {
			super(HttpStatus.FORBIDDEN, "forbidden", "Forbidden", detail);
		}

	}

	public static final class Unauthorized extends ApiException {

		public Unauthorized(String detail) {
			super(HttpStatus.UNAUTHORIZED, "unauthorized", "Unauthorized", detail);
		}

	}

	public static final class TooManyRequests extends ApiException {

		public TooManyRequests(String detail) {
			super(HttpStatus.TOO_MANY_REQUESTS, "rate-limited", "Too many requests", detail);
		}

	}

	public static final class PreconditionRequired extends ApiException {

		public PreconditionRequired(String detail) {
			super(HttpStatus.PRECONDITION_REQUIRED, "precondition-required", "Precondition required", detail);
		}

	}

	public static final class PreconditionFailed extends ApiException {

		public PreconditionFailed(String detail) {
			super(HttpStatus.PRECONDITION_FAILED, "precondition-failed", "Precondition failed", detail);
		}

	}

}
